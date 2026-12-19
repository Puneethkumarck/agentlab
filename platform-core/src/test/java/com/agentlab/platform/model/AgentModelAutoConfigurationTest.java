package com.agentlab.platform.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.advisor.ScreeningModelAdvisor;
import com.agentlab.platform.run.ModelPrices;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.http.okhttp.AnthropicHttpClientBuilderCustomizer;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.core.retry.RetryPolicy;

class AgentModelAutoConfigurationTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(AgentModelAutoConfiguration.class))
          .withUserConfiguration(Meters.class)
          .withPropertyValues(
              "agentlab.model.provider=anthropic",
              "agentlab.model.ids.anthropic=primary",
              "agentlab.model.fallback-ids.anthropic=fallback",
              "agentlab.model.prices.primary.input=1",
              "agentlab.model.prices.primary.output=2",
              "agentlab.model.prices.primary.cache-read=0",
              "agentlab.model.prices.primary.cache-write=0",
              "agentlab.model.prices.fallback.input=1",
              "agentlab.model.prices.fallback.output=2",
              "agentlab.model.prices.fallback.cache-read=0",
              "agentlab.model.prices.fallback.cache-write=0");

  @Test
  void shouldWireModelAccessForAnAgentThatSetsOnlyIdsAndPrices() {
    // when
    runner.run(context -> {
      // then
      assertThat(context).hasSingleBean(ModelPrices.class);
      assertThat(context).hasSingleBean(ModelFallbackAdvisor.class);
      assertThat(context).hasSingleBean(AnthropicHttpClientBuilderCustomizer.class);
      assertThat(context.getBean("modelCircuitBreaker", CircuitBreaker.class).getName())
          .isEqualTo("model-primary");
      assertThat(context.getBean(ModelPrices.class).byModel().keySet())
          .containsExactlyInAnyOrder("primary", "fallback");
      assertThat(
              context
                  .getBean(MeterRegistry.class)
                  .find("resilience4j.circuitbreaker.state")
                  .tag("name", "model-primary")
                  .meters())
          .isNotEmpty();
    });
  }

  @Test
  void shouldBackOffWhenTheAgentDefinesItsOwnBeans() {
    // when
    runner
        .withUserConfiguration(OwnBeans.class)
        .run(context -> {
          // then
          assertThat(context).hasSingleBean(ModelFallbackAdvisor.class);
          assertThat(context.getBean(ModelFallbackAdvisor.class)).isSameAs(OwnBeans.ADVISOR);
          assertThat(context.getBean(ModelPrices.class)).isSameAs(OwnBeans.PRICES);
          assertThat(context.getBean("modelCircuitBreaker")).isSameAs(OwnBeans.BREAKER);
        });
  }

  @Test
  void shouldStartWithoutTheOpenAiOrAnthropicSdk() {
    // when
    runner
        .withClassLoader(
            new FilteredClassLoader(
                "com.openai", "com.anthropic", "org.springframework.ai.anthropic"))
        .run(context -> {
          // then
          assertThat(context).hasNotFailed();
          assertThat(context).hasSingleBean(ModelFallbackAdvisor.class);
          assertThat(context).doesNotHaveBean("anthropicEmptyReplyCustomizer");
        });
  }

  @Test
  void shouldFailStartupWhenAModelHasNoPrice() {
    // when
    runner
        .withPropertyValues("agentlab.model.fallback-ids.anthropic=unpriced")
        .run(context -> {
          // then
          assertThat(context).hasFailed();
          assertThat(context.getStartupFailure())
              .rootCause()
              .hasMessage("No price for model unpriced; set agentlab.model.prices");
        });
  }

  @Test
  void shouldFailStartupWithoutAPinnedIdEvenWhenTheAgentBringsItsOwnPrices() {
    // when
    runner
        .withUserConfiguration(OwnPrices.class)
        .withPropertyValues(
            "agentlab.model.provider=ollama", "agentlab.model.fallback-ids.ollama=small")
        .run(context -> {
          // then
          assertThat(context).hasFailed();
          assertThat(context.getStartupFailure())
              .hasMessage("No pinned model ID for provider ollama; set agentlab.model.ids.ollama");
        });
  }

  @Test
  void shouldKeepTheModelCircuitBesideAnotherCircuitBreakerOfTheAgent() {
    // when
    runner
        .withUserConfiguration(OtherBreaker.class)
        .run(context -> {
          // then
          assertThat(context.getBean("modelCircuitBreaker", CircuitBreaker.class).getName())
              .isEqualTo("model-primary");
          assertThat(context.getBean("toolCircuitBreaker", CircuitBreaker.class).getName())
              .isEqualTo("tool");
        });
  }

  @Test
  void shouldWireTheScreeningModelWithACircuitOfItsOwn() {
    // when
    runner
        .withPropertyValues(
            "agentlab.model.screening.ids.anthropic=primary",
            "agentlab.model.screening.max-tokens=512")
        .run(context -> {
          // then
          assertThat(context).hasSingleBean(ScreeningModelAdvisor.class);
          assertThat(context).hasSingleBean(ModelFallbackAdvisor.class);
          assertThat(context.getBean("screeningCircuitBreaker", CircuitBreaker.class).getName())
              .isEqualTo("model-screening");
          assertThat(context.getBean("modelCircuitBreaker", CircuitBreaker.class).getName())
              .isEqualTo("model-primary");
          assertThat(
                  context
                      .getBean(MeterRegistry.class)
                      .find("resilience4j.circuitbreaker.state")
                      .tag("name", "model-screening")
                      .meters())
              .isNotEmpty();
        });
  }

  @Test
  void shouldWireNoScreeningModelUnlessTheAgentNamesOne() {
    // when
    runner.run(context -> {
      // then
      assertThat(context).doesNotHaveBean(ScreeningModelAdvisor.class);
      assertThat(context).doesNotHaveBean("screeningCircuitBreaker");
    });
  }

  @Test
  void shouldFailStartupWhenTheScreeningModelHasNoPrice() {
    // when
    runner
        .withPropertyValues(
            "agentlab.model.screening.ids.anthropic=unpriced",
            "agentlab.model.screening.max-tokens=512")
        .run(context -> {
          // then
          assertThat(context).hasFailed();
          assertThat(context.getStartupFailure())
              .rootCause()
              .hasMessage("No price for model unpriced; set agentlab.model.prices");
        });
  }

  @Test
  void shouldFailStartupWhenTheProviderHasNoScreeningModel() {
    // when
    runner
        .withPropertyValues(
            "agentlab.model.screening.ids.ollama=small", "agentlab.model.screening.max-tokens=512")
        .run(context -> {
          // then
          assertThat(context).hasFailed();
          assertThat(context.getStartupFailure())
              .rootCause()
              .hasMessage(
                  "No screening model ID for provider anthropic;"
                      + " set agentlab.model.screening.ids.anthropic");
        });
  }

  @Test
  void shouldFailStartupWhenTheScreeningModelHasNoOutputLimit() {
    // when
    runner
        .withPropertyValues("agentlab.model.screening.ids.anthropic=primary")
        .run(context -> {
          // then
          assertThat(context).hasFailed();
          assertThat(context.getStartupFailure())
              .rootCause()
              .hasMessage("agentlab.model.screening.max-tokens must be set and above 0: null");
        });
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class OwnPrices {

    @Bean
    ModelPrices modelPrices() {
      return new ModelPrices(java.util.Map.of());
    }
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class OtherBreaker {

    @Bean
    CircuitBreaker toolCircuitBreaker() {
      return CircuitBreaker.ofDefaults("tool");
    }
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class Meters {

    @Bean
    MeterRegistry meterRegistry() {
      return new SimpleMeterRegistry();
    }
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class OwnBeans {

    static final ModelPrices PRICES = new ModelPrices(java.util.Map.of());
    static final CircuitBreaker BREAKER = CircuitBreaker.ofDefaults("own");
    static final ModelFallbackAdvisor ADVISOR =
        new ModelFallbackAdvisor(
            "own-fallback",
            BREAKER,
            RetryPolicy.builder().maxRetries(0).build(),
            error -> false,
            new SimpleMeterRegistry());

    @Bean
    ModelPrices modelPrices() {
      return PRICES;
    }

    @Bean
    CircuitBreaker modelCircuitBreaker() {
      return BREAKER;
    }

    @Bean
    ModelFallbackAdvisor modelFallbackAdvisor() {
      return ADVISOR;
    }
  }
}
