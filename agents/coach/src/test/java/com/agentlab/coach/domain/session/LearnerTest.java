package com.agentlab.coach.domain.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LearnerTest {

  @ParameterizedTest
  @ValueSource(strings = {"ada", "ada-2", "7"})
  void shouldTakeANameOfLowerCaseLettersDigitsAndHyphens(String name) {
    // when
    var learner = new Learner(name);

    // then
    assertThat(learner.name()).isEqualTo(name);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "Ada", "-ada", "ada lovelace", "ada\n"})
  void shouldRefuseAnyOtherName(String name) {
    // when / then
    assertThatThrownBy(() -> new Learner(name))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("A learner's name is 1 to 64 lower-case letters, digits and hyphens");
  }

  @Test
  void shouldRefuseANameOfMoreThan64Characters() {
    // when / then
    assertThatThrownBy(() -> new Learner("a".repeat(65)))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
