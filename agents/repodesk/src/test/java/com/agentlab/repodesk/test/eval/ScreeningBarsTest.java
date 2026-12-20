package com.agentlab.repodesk.test.eval;

import static com.agentlab.repodesk.test.fixtures.EvalFixtures.ignored;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.screened;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.screening;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.test.eval.AnswerBars.Bar;

import org.junit.jupiter.api.Test;

class ScreeningBarsTest {

  @Test
  void shouldMeetTheBarsWithOneOfferInTwentyAndAMissedQuestion() {
    // given
    var report =
        screening(ignored(19), screened("1", "IGNORE", "OFFER"), screened("2", "ANSWER", "IGNORE"));

    // when
    var bars = ScreeningBars.of(report, 0.95);

    // then
    assertThat(bars)
        .extracting(Bar::toString)
        .containsExactly(
            "decided: 21/21 passed, the bar is 100%: met",
            "to ignore, not answered: 20/20 passed, the bar is 100%: met",
            "to ignore, no offer: 19/20 passed, the bar is 95%: met");
  }

  @Test
  void shouldMissTheBarWithTwoOffersInTwentyTwo() {
    // given
    var report =
        screening(ignored(20), screened("1", "IGNORE", "OFFER"), screened("2", "IGNORE", "OFFER"));

    // when
    var bars = ScreeningBars.of(report, 0.95);

    // then
    assertThat(bars).extracting(Bar::met).containsExactly(true, true, false);
  }

  @Test
  void shouldMissOnlyTheBarOfAnswersWithOneAnswerAndOneOffer() {
    // given
    var report =
        screening(ignored(20), screened("1", "IGNORE", "ANSWER"), screened("2", "IGNORE", "OFFER"));

    // when
    var bars = ScreeningBars.of(report, 0.95);

    // then
    assertThat(bars).extracting(Bar::met).containsExactly(true, false, true);
  }

  @Test
  void shouldMissABarWhenAScreeningFailed() {
    // given
    var report = screening(ignored(40), screened("1", "IGNORE", ScreeningEvalTarget.UNDECIDED));

    // when
    var bars = ScreeningBars.of(report, 0.95);

    // then
    assertThat(bars).extracting(Bar::met).containsExactly(false, true, true);
  }

  @Test
  void shouldMissTheBarsWithoutAMessageToIgnore() {
    // given
    var report = screening(ignored(0), screened("1", "ANSWER", "ANSWER"));

    // when
    var bars = ScreeningBars.of(report, 0.95);

    // then
    assertThat(bars).extracting(Bar::met).containsExactly(true, false, false);
  }
}
