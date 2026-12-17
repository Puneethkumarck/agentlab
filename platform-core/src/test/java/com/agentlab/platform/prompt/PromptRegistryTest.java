package com.agentlab.platform.prompt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PromptRegistryTest {

  private final PromptRegistry registry = new PromptRegistry();

  @Test
  void shouldLoadPromptByIdAndVersion() {
    // when
    var prompt = registry.load("greeting", "v1");

    // then
    assertThat(prompt).isEqualTo(new VersionedPrompt("greeting", "v1", "You greet people.\n"));
  }

  @Test
  void shouldFailWhenPromptIsMissing() {
    // when/then
    assertThatThrownBy(() -> registry.load("greeting", "v9"))
        .isInstanceOf(PromptNotFoundException.class)
        .hasMessage("No prompt greeting at version v9 (prompts/greeting/v9.md)");
  }
}
