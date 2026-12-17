package com.agentlab.platform.advisor;

import com.agentlab.platform.run.RunContext;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;

import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.part.ReasoningPart;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;

/**
 * Retries transient model failures, keeps the primary model behind a circuit breaker, and sends a
 * call the primary cannot serve to the fallback model (AG-M7, AG-M8). Innermost advisor: a failed
 * primary plus the fallback's reply count as one step.
 */
@Slf4j
public class ModelFallbackAdvisor implements CallAdvisor {

  public static final int ORDER = ToolCallingAdvisor.DEFAULT_ORDER + 20;

  private final String fallbackModel;
  private final CircuitBreaker breaker;
  private final RetryTemplate retry;
  private final Predicate<Throwable> transientError;

  public ModelFallbackAdvisor(
      String fallbackModel,
      CircuitBreaker breaker,
      RetryPolicy retryPolicy,
      Predicate<Throwable> transientError) {
    this.fallbackModel = fallbackModel;
    this.breaker = breaker;
    this.retry = new RetryTemplate(retryPolicy);
    this.transientError = transientError;
  }

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    var run = RunBudgetAdvisor.runOf(request.prompt()).orElse(null);
    if (run != null && run.onFallbackModel()) {
      return fallback(request, chain, run);
    }
    if (!breaker.tryAcquirePermission()) {
      log.warn("primary model circuit open, using fallback model {}", fallbackModel);
      return fallback(request, chain, run);
    }
    var start = breaker.getCurrentTimestamp();
    try {
      var response = withRetries(request, chain);
      breaker.onSuccess(breaker.getCurrentTimestamp() - start, breaker.getTimestampUnit());
      return response;
    } catch (RuntimeException failure) {
      if (!transientError.test(failure)) {
        breaker.releasePermission();
        throw failure;
      }
      breaker.onError(breaker.getCurrentTimestamp() - start, breaker.getTimestampUnit(), failure);
      log.warn(
          "primary model failed after retries, using fallback model {}: {}",
          fallbackModel,
          failure.getClass().getSimpleName());
      return fallback(request, chain, run);
    }
  }

  private ChatClientResponse fallback(
      ChatClientRequest request, CallAdvisorChain chain, @Nullable RunContext run) {
    if (run != null) {
      run.switchToFallbackModel();
    }
    var prompt = request.prompt();
    var messages =
        prompt.getInstructions().stream().map(ModelFallbackAdvisor::withoutReasoning).toList();
    var options = prompt.getOptions();
    var fallbackOptions =
        options == null
            ? ChatOptions.builder().model(fallbackModel).build()
            : options.mutate().model(fallbackModel).build();
    var fallbackRequest =
        request
            .mutate()
            .prompt(prompt.mutate().messages(messages).chatOptions(fallbackOptions).build())
            .build();
    try {
      return withRetries(fallbackRequest, chain);
    } catch (RuntimeException failure) {
      if (transientError.test(failure)) {
        throw ModelUnavailableException.afterFallback(run == null ? null : run.id(), failure);
      }
      throw failure;
    }
  }

  private ChatClientResponse withRetries(ChatClientRequest request, CallAdvisorChain chain) {
    try {
      return retry.execute(() -> chain.copy(this).nextCall(request));
    } catch (RetryException exhausted) {
      if (exhausted.getLastException() instanceof RuntimeException last) {
        throw last;
      }
      throw new IllegalStateException("Model call failed", exhausted.getLastException());
    }
  }

  private static Message withoutReasoning(Message message) {
    if (message instanceof AssistantMessage assistant && !assistant.getReasoning().isEmpty()) {
      return AssistantMessage.builder()
          .parts(
              assistant.getParts().stream()
                  .filter(part -> !(part instanceof ReasoningPart))
                  .toList())
          .properties(assistant.getMetadata())
          .build();
    }
    return message;
  }

  @Override
  public String getName() {
    return "model-fallback";
  }

  @Override
  public int getOrder() {
    return ORDER;
  }
}
