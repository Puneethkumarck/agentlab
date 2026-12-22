package com.agentlab.coach.domain.text;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WordingTest {

  private static final String TEXT = "It\u2019s the \u201cloop\u201d:\n a  <b> & R&D.";

  @ParameterizedTest
  @ValueSource(
      strings = {"It's the \"loop\"", "IT\u2019S THE", "loop\": a <b>", "&lt;b&gt; &amp; R&amp;D"})
  void shouldFindAQuoteWhateverItsCaseSpacingAndQuoteMarks(String quote) {
    // when
    var found = Wording.contains(TEXT, quote);

    // then
    assertThat(found).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "  ", ".", "a loop", "loops"})
  void shouldNotFindOtherWordsOrAQuoteWithoutAny(String quote) {
    // when
    var found = Wording.contains(TEXT, quote);

    // then
    assertThat(found).isFalse();
  }

  @Test
  void shouldLevelTextToOneLineWithPlainQuoteMarks() {
    // when
    var level = Wording.level(TEXT);

    // then
    assertThat(level).isEqualTo("It's the \"loop\": a <b> & R&D.");
  }
}
