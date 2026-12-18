package com.agentlab.platform.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.telemetry.RunTelemetry;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.MeterRegistry;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.http.okhttp.AnthropicHttpClientBuilderCustomizer;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest(classes = ModelTestApplication.class, properties = "spring.config.name=model-agent")
class AgentModelAutoConfigurationIntegrationTest {

  @Autowired private ApplicationContext context;

  @Test
  void shouldWireModelAccessForAnAgentThatSetsOnlyIdsAndPrices() {
    // when
    var prices = context.getBean(ModelPrices.class);

    // then
    assertThat(prices.byModel().keySet())
        .containsExactlyInAnyOrder("claude-opus-5-5", "claude-sonnet-5-5");
    assertThat(context.getBeansOfType(ModelFallbackAdvisor.class)).hasSize(1);
    assertThat(context.getBean("modelCircuitBreaker", CircuitBreaker.class).getName())
        .isEqualTo("model-primary");
    assertThat(context.getBeansOfType(AnthropicHttpClientBuilderCustomizer.class)).hasSize(1);
    assertThat(context.getBean(ChatModel.class)).isInstanceOf(AnthropicChatModel.class);
  }

  @Test
  void shouldGiveRunTelemetryThePlatformsPrices() {
    // when
    var telemetry = context.getBeansOfType(RunTelemetry.class);

    // then
    assertThat(telemetry).hasSize(1);
  }

  @Test
  void shouldKeepTheOpenAiDecisionModelOffWithoutAnOpenAiKey() {
    // when
    var decision = context.getEnvironment().getProperty("spring.ai.model.decision");

    // then
    assertThat(decision).isEqualTo("none");
    assertThat(context.containsBean("openAiDecisionModel")).isFalse();
  }

  @Test
  void shouldTagThePrimaryCircuitMetricsWithTheAgent() {
    // when
    var state =
        context
            .getBean(MeterRegistry.class)
            .find("resilience4j.circuitbreaker.state")
            .tag("name", "model-primary")
            .meters();

    // then
    assertThat(state).isNotEmpty();
  }
}
