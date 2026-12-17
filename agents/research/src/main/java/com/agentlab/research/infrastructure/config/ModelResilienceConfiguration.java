package com.agentlab.research.infrastructure.config;

import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.run.ModelPrices;
import com.agentlab.research.application.config.ResearchProperties;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;

import org.springframework.ai.anthropic.http.okhttp.AnthropicHttpClientBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;

@Slf4j
@Configuration(proxyBeanMethods = false)
public class ModelResilienceConfiguration {

  @Bean
  AnthropicHttpClientBuilderCustomizer anthropicEmptyReplyCustomizer() {
    return builder -> builder.interceptor(new AnthropicEmptyReplyInterceptor());
  }

  @Bean
  ModelPrices modelPrices(ResearchProperties properties) {
    return new ModelPrices(properties.model().selectedPrices());
  }

  @Bean
  CircuitBreaker modelCircuitBreaker(ResearchProperties properties, MeterRegistry meters) {
    var settings = properties.model().circuitBreaker();
    var breakers = CircuitBreakerRegistry.ofDefaults();
    TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(breakers).bindTo(meters);
    var breaker =
        breakers.circuitBreaker(
            "model-primary",
            CircuitBreakerConfig.custom()
                .failureRateThreshold(settings.failureRateThreshold())
                .slidingWindowSize(settings.slidingWindowSize())
                .minimumNumberOfCalls(settings.minimumNumberOfCalls())
                .waitDurationInOpenState(settings.waitDurationInOpenState())
                .recordException(ModelErrors::isTransient)
                .build());
    breaker
        .getEventPublisher()
        .onStateTransition(
            event -> log.warn("primary model circuit: {}", event.getStateTransition()));
    return breaker;
  }

  @Bean
  ModelFallbackAdvisor modelFallbackAdvisor(
      ResearchProperties properties, CircuitBreaker modelCircuitBreaker, MeterRegistry meters) {
    var model = properties.model();
    var retry = model.retry();
    return new ModelFallbackAdvisor(
        model.fallbackId(),
        modelCircuitBreaker,
        RetryPolicy.builder()
            .maxRetries(retry.maxRetries())
            .delay(retry.delay())
            .multiplier(retry.multiplier())
            .maxDelay(retry.maxDelay())
            .predicate(ModelErrors::isTransient)
            .build(),
        ModelErrors::isTransient,
        meters);
  }
}
