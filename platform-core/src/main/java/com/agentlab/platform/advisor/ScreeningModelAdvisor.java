package com.agentlab.platform.advisor;

import com.agentlab.platform.run.RunContext;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;

import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;

@Slf4j
public class ScreeningModelAdvisor implements CallAdvisor {

  public static final int ORDER = ModelFallbackAdvisor.ORDER;

  private final CircuitBreaker breaker;
  private final RetryTemplate retry;
  private final Predicate<Throwable> transientError;

  public ScreeningModelAdvisor(
      CircuitBreaker breaker, RetryPolicy retryPolicy, Predicate<Throwable> transientError) {
    this.breaker = breaker;
    this.retry = new RetryTemplate(retryPolicy);
    this.transientError = transientError;
  }

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    var run = RunBudgetAdvisor.runOf(request.prompt()).orElse(null);
    if (!breaker.tryAcquirePermission()) {
      throw unavailable(run, CallNotPermittedException.createCallNotPermittedException(breaker));
    }
    var start = breaker.getCurrentTimestamp();
    try {
      var response = retry.execute(() -> chain.copy(this).nextCall(request));
      breaker.onSuccess(breaker.getCurrentTimestamp() - start, breaker.getTimestampUnit());
      return ModelCalls.recorded(run, request, response);
    } catch (RetryException exhausted) {
      var failure = exhausted.getLastException();
      if (!transientError.test(failure)) {
        breaker.releasePermission();
        throw ModelCalls.unchecked(failure);
      }
      breaker.onError(breaker.getCurrentTimestamp() - start, breaker.getTimestampUnit(), failure);
      log.warn("screening model failed after retries: {}", failure.getClass().getSimpleName());
      throw unavailable(run, failure);
    }
  }

  private static ModelUnavailableException unavailable(
      @Nullable RunContext run, Throwable failure) {
    return ModelUnavailableException.ofScreening(run == null ? null : run.id(), failure);
  }

  @Override
  public String getName() {
    return "screening-model";
  }

  @Override
  public int getOrder() {
    return ORDER;
  }
}
