package com.agentlab.regulation.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SavedRunIdTest {

  @ParameterizedTest
  @ValueSource(strings = {"a", "Order_7-b", "3f2b8c1e-0d4a-4a53-9a51-1f0c7f3f7a11"})
  void shouldTakeLettersDigitsHyphensAndUnderscores(String value) {
    // when
    var id = new SavedRunId(value);

    // then
    assertThat(id).hasToString(value);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", " ", "a b", "a/b", "é", "a\n"})
  void shouldRefuseOtherCharacters(String value) {
    // when
    var thrown = catchThrowable(() -> new SavedRunId(value));

    // then
    assertThat(thrown).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRefuseMoreThan64Characters() {
    // given
    var value = "a".repeat(65);

    // when
    var thrown = catchThrowable(() -> new SavedRunId(value));

    // then
    assertThat(thrown).isInstanceOf(IllegalArgumentException.class);
  }
}
