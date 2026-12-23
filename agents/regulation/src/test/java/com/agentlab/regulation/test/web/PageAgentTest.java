package com.agentlab.regulation.test.web;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class PageAgentTest {

  private static final List<String> KEYS = List.of("ANTHROPIC_API_KEY", "OPENAI_API_KEY");

  @Test
  void shouldRefuseToStartWithAProviderKeyAndNotShowIt() {
    // given
    var environment = Map.of("PATH", "/bin", "OPENAI_API_KEY", "made-up-value");

    // when / then
    assertThatThrownBy(() -> PageAgent.refuseKeys(KEYS, environment))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("OPENAI_API_KEY")
        .hasMessageNotContaining("made-up-value");
  }

  @Test
  void shouldStartWithoutAProviderKey() {
    // when / then
    assertThatCode(() -> PageAgent.refuseKeys(KEYS, Map.of("PATH", "/bin")))
        .doesNotThrowAnyException();
  }
}
