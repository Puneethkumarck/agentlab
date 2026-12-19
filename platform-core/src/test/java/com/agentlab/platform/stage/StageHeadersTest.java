package com.agentlab.platform.stage;

import static com.agentlab.platform.stage.StageFixtures.INPUT;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.ollama.api.OllamaChatOptions;

class StageHeadersTest {

  @Test
  void shouldKeepHeadersTheOptionsAlreadyHave() {
    // given
    var options =
        AnthropicChatOptions.builder().model("primary").httpHeaders(Map.of("X-Other", "1")).build();

    // when
    var named = StageHeaders.name(options, "berths", INPUT);

    // then
    assertThat(named)
        .isEqualTo(
            AnthropicChatOptions.builder()
                .model("primary")
                .httpHeaders(
                    Map.of("X-Other", "1", "X-Stage", "berths", "X-Stage-Input", "items=1,2"))
                .build());
  }

  @Test
  void shouldLeaveOptionsOfAnotherProviderAlone() {
    // given
    var options = OllamaChatOptions.builder().model("primary").build();

    // when
    var named = StageHeaders.name(options, "berths", INPUT);

    // then
    assertThat(named).isSameAs(options);
  }
}
