package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.stage.StageCaller;

import io.micrometer.common.KeyValue;
import io.micrometer.common.KeyValues;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.ai.chat.prompt.Prompt;

class StageObservationFilterTest {

  private final StageObservationFilter filter = new StageObservationFilter();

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
}
