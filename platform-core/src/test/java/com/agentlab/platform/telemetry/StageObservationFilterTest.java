package com.agentlab.platform.telemetry;

import static com.agentlab.platform.telemetry.TelemetryFixtures.answeredStageCall;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.ModelPrice;
import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.stage.StageCaller;

import io.micrometer.common.KeyValue;
import io.micrometer.common.KeyValues;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.ai.chat.prompt.Prompt;

class StageObservationFilterTest {

  private final StageObservationFilter filter =
      new StageObservationFilter(
          new ModelPrices(
              Map.of(
                  "priced",
                  new ModelPrice(
                      new BigDecimal("4"),
                      new BigDecimal("20"),
                      new BigDecimal("0.20"),
                      new BigDecimal("5")))));

  @Test
  void shouldNameTheStageOfAStagesCall() {
    // given
    var options =
        AnthropicChatOptions.builder().toolContext(Map.of(StageCaller.STAGE_KEY, "digest")).build();
    var call =
        ChatModelObservationContext.builder()
            .prompt(new Prompt("hello", options))
            .provider("anthropic")
            .build();

    // when
    var mapped = filter.map(call);

    // then
    assertThat(mapped.getHighCardinalityKeyValues())
        .isEqualTo(KeyValues.of(KeyValue.of("agentlab.stage", "digest")));
  }

  @Test
  void shouldAddNothingToACallOutsideAStage() {
    // given
    var call =
        ChatModelObservationContext.builder()
            .prompt(new Prompt("hello", AnthropicChatOptions.builder().build()))
            .provider("anthropic")
            .build();

    // when
    var mapped = filter.map(call);

    // then
    assertThat(mapped.getHighCardinalityKeyValues()).isEqualTo(KeyValues.empty());
  }

  @Test
  void shouldPriceAStagesCallByTheModelItAsked() {
    // given
    var call = answeredStageCall("priced");

    // when
    var mapped = filter.map(call);

    // then
    assertThat(mapped.getHighCardinalityKeyValues())
        .isEqualTo(
            KeyValues.of(
                KeyValue.of("agentlab.stage", "group"),
                KeyValue.of("agentlab.call.cost_usd", "0.0014")));
  }

  @Test
  void shouldNameNoCostForAModelWithoutAPrice() {
    // given
    var call = answeredStageCall("unpriced");

    // when
    var mapped = filter.map(call);

    // then
    assertThat(mapped.getHighCardinalityKeyValues())
        .isEqualTo(KeyValues.of(KeyValue.of("agentlab.stage", "group")));
  }
}
