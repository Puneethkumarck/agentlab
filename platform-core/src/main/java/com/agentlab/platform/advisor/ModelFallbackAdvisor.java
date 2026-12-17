package com.agentlab.platform.advisor;

import com.agentlab.platform.run.ModelCall;
import com.agentlab.platform.run.RunContext;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;

import java.util.function.Predicate;
import java.util.stream.IntStream;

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

@Slf4j
public class ModelFallbackAdvisor implements CallAdvisor {

  public static final int ORDER = ToolCallingAdvisor.DEFAULT_ORDER + 20;

  private final String fallbackModel;
  private final CircuitBreaker breaker;
  private final RetryTemplate retry;
  private final Predicate<Throwable> transientError;
  private final Counter fallbacks;

  public ModelFallbackAdvisor(
      String fallbackModel,
      CircuitBreaker breaker,
      RetryPolicy retryPolicy,
      Predicate<Throwable> transientError,
      MeterRegistry meters) {
    this.fallbackModel = fallbackModel;
    this.breaker = breaker;
    this.retry = new RetryTemplate(retryPolicy);
    this.transientError = transientError;
    this.fallbacks =
        Counter.builder("agentlab.model.fallbacks")
            .description("Model calls sent to the fallback model")
            .tag("model", fallbackModel)
            .register(meters);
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
      var response = retry.execute(() -> chain.copy(this).nextCall(request));
      breaker.onSuccess(breaker.getCurrentTimestamp() - start, breaker.getTimestampUnit());
      return recorded(run, request, response);
    } catch (RetryException exhausted) {
      var failure = exhausted.getLastException();
      if (!transientError.test(failure)) {
        breaker.releasePermission();
        throw rethrown(failure);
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
    fallbacks.increment();
    var prompt = request.prompt();
    var history = prompt.getInstructions();
    if (run != null) {
      run.switchToFallbackModel(history.size());
    }
    var beforeSwitch = run == null ? history.size() : run.messagesBeforeFallback();
    var messages =
        IntStream.range(0, history.size())
            .mapToObj(index ->
                index < beforeSwitch ? withoutReasoning(history.get(index)) : history.get(index))
            .toList();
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
      return recorded(
          run, fallbackRequest, retry.execute(() -> chain.copy(this).nextCall(fallbackRequest)));
    } catch (RetryException exhausted) {
      var failure = exhausted.getLastException();
      if (transientError.test(failure)) {
        throw ModelUnavailableException.afterFallback(run == null ? null : run.id(), failure);
      }
      throw rethrown(failure);
    }
  }

  private static ChatClientResponse recorded(
      @Nullable RunContext run, ChatClientRequest request, ChatClientResponse response) {
    if (run != null) {
      var reply = response.chatResponse();
      ModelReplies.model(request.prompt(), reply)
          .ifPresent(model -> run.recordCall(new ModelCall(model, ModelReplies.usage(reply))));
    }
    return response;
  }

  private static RuntimeException rethrown(Throwable failure) {
    return failure instanceof RuntimeException unchecked
        ? unchecked
        : new IllegalStateException("Model call failed", failure);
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
