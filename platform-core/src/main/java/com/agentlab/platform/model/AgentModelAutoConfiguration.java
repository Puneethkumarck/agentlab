package com.agentlab.platform.model;

import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.advisor.ScreeningModelAdvisor;
import com.agentlab.platform.run.ModelPrices;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;

import org.springframework.ai.anthropic.http.okhttp.AnthropicHttpClientBuilderCustomizer;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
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
  static final String SCREENING_CIRCUIT = "model-screening";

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
    return circuit(PRIMARY_CIRCUIT, model, meters);
  }

  @Bean
  @ConditionalOnMissingBean
  ModelFallbackAdvisor modelFallbackAdvisor(
      AgentModelProperties model,
      @Qualifier("modelCircuitBreaker") CircuitBreaker breaker,
      MeterRegistry meters) {
    return new ModelFallbackAdvisor(
        model.fallbackId(), breaker, retryPolicy(model), ModelErrors::isTransient, meters);
  }

  private static CircuitBreaker circuit(
      String name, AgentModelProperties model, MeterRegistry meters) {
    var settings = model.circuitBreaker();
    var breakers = CircuitBreakerRegistry.ofDefaults();
    TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(breakers).bindTo(meters);
    var breaker =
        breakers.circuitBreaker(
            name,
            CircuitBreakerConfig.custom()
                .failureRateThreshold(settings.failureRateThreshold())
                .slidingWindowSize(settings.slidingWindowSize())
                .minimumNumberOfCalls(settings.minimumNumberOfCalls())
                .waitDurationInOpenState(settings.waitDurationInOpenState())
                .recordException(ModelErrors::isTransient)
                .build());
    breaker
        .getEventPublisher()
        .onStateTransition(event -> log.warn("circuit {}: {}", name, event.getStateTransition()));
    return breaker;
  }

  private static RetryPolicy retryPolicy(AgentModelProperties model) {
    var retry = model.retry();
    return RetryPolicy.builder()
        .maxRetries(retry.maxRetries())
        .delay(retry.delay())
        .multiplier(retry.multiplier())
        .maxDelay(retry.maxDelay())
        .predicate(ModelErrors::isTransient)
        .build();
  }

  @Configuration(proxyBeanMethods = false)
  @ConditionalOnProperty(AgentModelProperties.PREFIX + ".screening.max-tokens")
  static class Screening {

    @Bean
    @ConditionalOnMissingBean(name = "screeningCircuitBreaker")
    CircuitBreaker screeningCircuitBreaker(AgentModelProperties model, MeterRegistry meters) {
      return circuit(SCREENING_CIRCUIT, model, meters);
    }

    @Bean
    @ConditionalOnMissingBean
    ScreeningModelAdvisor screeningModelAdvisor(
        AgentModelProperties model, @Qualifier("screeningCircuitBreaker") CircuitBreaker breaker) {
      return new ScreeningModelAdvisor(breaker, retryPolicy(model), ModelErrors::isTransient);
    }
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
