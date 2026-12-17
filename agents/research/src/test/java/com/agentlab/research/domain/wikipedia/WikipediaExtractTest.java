package com.agentlab.research.domain.wikipedia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class WikipediaExtractTest {

  @Test
  void shouldKeepTextWithinCapUnchanged() {
    // when
    var extract = WikipediaExtract.bounded("The Oceanarium opened in 1998.", 100);

    // then
    assertThat(extract).isEqualTo(new WikipediaExtract("The Oceanarium opened in 1998.", false));
  }

  @Test
  void shouldCutAtLastParagraphInsideCap() {
    // given
    var text = "First paragraph is here.\n\nSecond paragraph runs on and on past the cap.";

    // when
    var extract = WikipediaExtract.bounded(text, 40);

    // then
    assertThat(extract).isEqualTo(new WikipediaExtract("First paragraph is here.", true));
  }

  @Test
  void shouldCutAtLastSentenceWhenNoParagraphFits() {
    // given
    var text = "It opened in 1998. It holds sharks. It is in Lisbon and very large indeed.";

    // when
    var extract = WikipediaExtract.bounded(text, 50);

    // then
    assertThat(extract)
        .isEqualTo(new WikipediaExtract("It opened in 1998. It holds sharks.", true));
  }

  @Test
  void shouldCutHardWhenNoBoundaryFallsInSecondHalf() {
    // given
    var text = "abcdefghijklmnopqrstuvwxyz";

    // when
    var extract = WikipediaExtract.bounded(text, 10);

    // then
    assertThat(extract).isEqualTo(new WikipediaExtract("abcdefghij", true));
  }

  @Test
  void shouldNotSplitSurrogatePairAtHardCut() {
    // given
    var text = "abcd\uD83D\uDC1Fefgh";

    // when
    var extract = WikipediaExtract.bounded(text, 5);

    // then
    assertThat(extract).isEqualTo(new WikipediaExtract("abcd", true));
  }

  @Test
  void shouldIgnoreSentenceEndInFirstHalfAndCutAtLastSpace() {
    // given
    var text = "Short one. " + "word ".repeat(12);

    // when
    var extract = WikipediaExtract.bounded(text, 40);

    // then
    assertThat(extract)
        .isEqualTo(new WikipediaExtract("Short one. word word word word word", true));
  }

  @Test
  void shouldRejectNonPositiveCap() {
    // when/then
    assertThatThrownBy(() -> WikipediaExtract.bounded("text", 0))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("maxChars must be positive: 0");
  }
}
