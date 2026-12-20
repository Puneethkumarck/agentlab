package com.agentlab.repodesk.domain.feedback;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ThumbTest {

  @ParameterizedTest
  @CsvSource({
    "+1, UP",
    "thumbsup, UP",
    "thumbsup::skin-tone-6, UP",
    "-1, DOWN",
    "thumbsdown, DOWN",
    "-1::skin-tone-2, DOWN"
  })
  void shouldKnowAThumbInAnySkinTone(String emoji, Thumb expected) {
    // when
    var thumb = Thumb.of(emoji);

    // then
    assertThat(thumb).contains(expected);
  }

  @ParameterizedTest
  @ValueSource(strings = {"eyes", "wave::skin-tone-3", "+100", ""})
  void shouldLeaveOtherEmojis(String emoji) {
    // when
    var thumb = Thumb.of(emoji);

    // then
    assertThat(thumb).isEmpty();
  }
}
