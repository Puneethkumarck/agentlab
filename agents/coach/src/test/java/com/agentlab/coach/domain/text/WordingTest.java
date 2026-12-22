package com.agentlab.coach.domain.text;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class WordingTest {

  private static final String TEXT =
      "It\u2019s the \u201cLoop\u201d:\n a  <b> & R&D. Escape < as &lt; in HTML.";

  @ParameterizedTest
  @CsvSource(
      quoteCharacter = '|',
      value = {
        "it\u2019s THE \"loop\", It's the \"Loop\"",
        "loop\u201d: a <b>, Loop\": a <b>",
        "&lt;b&gt; &amp; r&amp;d, <b> & R&D",
        "< as &lt; in, < as &lt; in",
        "&lt; as &amp;lt; in, < as &lt; in"
      })
  void shouldGiveTheWordsOfTheTextWhateverTheQuotesCaseSpacingAndEscapes(
      String quote, String expected) {
    // when
    var passage = Wording.passage(TEXT, quote);

    // then
    assertThat(passage).contains(expected);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "  ", ".", "a loop", "loops"})
  void shouldNotFindOtherWordsOrAQuoteWithoutAny(String quote) {
    // when
    var passage = Wording.passage(TEXT, quote);

    // then
    assertThat(passage).isEmpty();
  }
}
