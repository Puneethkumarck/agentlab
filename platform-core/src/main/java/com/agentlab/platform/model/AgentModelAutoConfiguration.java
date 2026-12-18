package com.agentlab.platform.model;

import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.run.ModelPrices;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;

import org.springframework.ai.anthropic.http.okhttp.AnthropicHttpClientBuilderCustomizer;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;

@Slf4j
@AutoConfiguration(
    afterName =
        "org.springframework.boot.micrometer.metrics.autoconfigure.CompositeMeterRegistryAutoConfiguration")
@EnableConfigurationProperties(AgentModelProperties.class)
public class AgentModelAutoConfiguration {

  static final String PRIMARY_CIRCUIT = "model-primary";

  // Runs whichever model beans the agent replaces, so a missing ID or price always fails startup.
  @Bean
  SmartInitializingSingleton agentModelSettingsCheck(AgentModelProperties model) {
    return model::selectedPrices;
  }

  @Bean
  @ConditionalOnMissingBean
  ModelPrices modelPrices(AgentModelProperties model) {
    return new ModelPrices(model.selectedPrices());
  }

  @Bean
  @ConditionalOnMissingBean(name = "modelCircuitBreaker")
  CircuitBreaker modelCircuitBreaker(AgentModelProperties model, MeterRegistry meters) {
    var settings = model.circuitBreaker();
    var breakers = CircuitBreakerRegistry.ofDefaults();
    TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(breakers).bindTo(meters);
    var breaker =
        breakers.circuitBreaker(
            PRIMARY_CIRCUIT,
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
  @ConditionalOnMissingBean
  ModelFallbackAdvisor modelFallbackAdvisor(
      AgentModelProperties model, CircuitBreaker modelCircuitBreaker, MeterRegistry meters) {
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

  @Configuration(proxyBeanMethods = false)
  @ConditionalOnClass(AnthropicHttpClientBuilderCustomizer.class)
  static class AnthropicReplies {

    @Bean
    @ConditionalOnMissingBean(name = "anthropicEmptyReplyCustomizer")
    AnthropicHttpClientBuilderCustomizer anthropicEmptyReplyCustomizer() {
      return builder -> builder.interceptor(new AnthropicEmptyReplyInterceptor());
    }
  }
}
