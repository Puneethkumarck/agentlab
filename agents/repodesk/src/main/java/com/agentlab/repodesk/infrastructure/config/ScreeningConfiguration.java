package com.agentlab.repodesk.infrastructure.config;

import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.application.config.TypeSafeProperties;
import com.agentlab.repodesk.domain.channel.Screener;
import com.agentlab.repodesk.domain.spending.DailyCap;
import com.agentlab.repodesk.infrastructure.client.typesafe.JevScreenerAdapter;

import io.micrometer.observation.ObservationRegistry;
import lombok.extern.slf4j.Slf4j;

import org.springframework.ai.decision.DecisionModel;
import org.springframework.ai.systemone.SystemOneDecisionModel;
import org.springframework.ai.systemone.api.SystemOneApi;
import org.springframework.ai.systemone.api.SystemOneClient;
import org.springframework.ai.systemone.api.SystemOneResponseErrorHandler;
import org.springframework.ai.systemone.api.SystemOneRetryUtils;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Slf4j
@Configuration(proxyBeanMethods = false)
public class ScreeningConfiguration {

  private static final SystemOneResponseErrorHandler ERRORS = new SystemOneResponseErrorHandler();

  static class KeyIsSet implements Condition {

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
      return StringUtils.hasText(
          context.getEnvironment().getProperty("application.clients.typesafe.api-key"));
    }
  }

  @Bean
  SmartInitializingSingleton screeningCheck(TypeSafeProperties properties) {
    return () -> {
      if (!properties.hasApiKey()) {
        log.warn("Only mentions are answered: TYPESAFE_API_KEY is not set, so nothing is screened");
      }
    };
  }

  @Bean
  @Conditional(KeyIsSet.class)
  DecisionModel jev(
      TypeSafeProperties typeSafe, RepodeskProperties repodesk, ObservationRegistry observations) {
    var model = repodesk.screening().model();
    return SystemOneDecisionModel.builder(
            new SystemOneClient(api(typeSafe), model, retries(typeSafe)))
        .observationRegistry(observations)
        .build();
  }

  @Bean
  @Conditional(KeyIsSet.class)
  Screener screener(
      DecisionModel jev,
      Guardrails guardrails,
      ObservationRegistry observations,
      PromptRegistry prompts,
      RepodeskProperties properties,
      DailyCap cap) {
    return new JevScreenerAdapter(jev, guardrails, observations, prompts, properties, cap);
  }

  private static SystemOneApi api(TypeSafeProperties properties) {
    var requests = new SimpleClientHttpRequestFactory();
    requests.setConnectTimeout(properties.connectTimeout());
    requests.setReadTimeout(properties.readTimeout());
    return SystemOneApi.builder()
        .baseUrl(properties.url())
        .apiKey(properties.apiKey())
        .restClientBuilder(RestClient.builder().requestFactory(requests))
        .responseErrorHandler((request, response) -> {
          throw ERRORS.toException(
              response.getStatusCode().value(),
              null,
              response.getHeaders(),
              "POST " + request.getURI().getPath());
        })
        .build();
  }

  private static RetryTemplate retries(TypeSafeProperties properties) {
    return new RetryTemplate(
        SystemOneRetryUtils.retryPolicy(
            properties.maxRetries(),
            properties.retryDelay(),
            properties.retryDelay().multipliedBy(4),
            properties.retryTimeout()));
  }
}
