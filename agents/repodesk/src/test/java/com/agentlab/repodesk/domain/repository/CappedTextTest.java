package com.agentlab.repodesk.domain.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CappedTextTest {

  @ParameterizedTest
  @CsvSource({
    "abc, 3, abc, false",
    "abcd, 3, abc, true",
    "ab😀, 3, ab, true",
    "ab😀, 4, ab😀, false"
  })
  void shouldCutTextThatIsLongerThanTheCap(String text, int cap, String kept, boolean cut) {
    // given
    var expected = new CappedText(kept, text.length(), cut);

    // when
    var capped = CappedText.of(text, cap);

    // then
    assertThat(capped).isEqualTo(expected);
  }

  @ParameterizedTest
  @CsvSource({"abc, 3, abc, false", "ab|cd|ef, 5, ef, true", "abcdef, 3, def, true"})
  void shouldKeepTheEndFromTheStartOfALine(String text, int cap, String kept, boolean cut) {
    // given
    var lines = text.replace('|', '\n');
    var expected = new CappedText(kept, lines.length(), cut);

    // when
    var capped = CappedText.endOf(lines, cap);

    // then
    assertThat(capped).isEqualTo(expected);
  }
}
