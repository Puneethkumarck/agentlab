package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.KEY;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.measured;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.result;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class RepeatReportTest {

  @Test
  void shouldListAQuestionThatPassesLessOftenWithTheReason() {
    // given
    var passed = measured(result("direct", "Is it so in the EU?", true, "mica:1"));
    var failed = measured(result("direct", "Is it so in the EU?", false, "mica:2"));

    // when
    var text =
        new RepeatReport(
                KEY, List.of(passed, passed, passed), List.of(passed, failed, failed), "60000")
            .text();

    // then
    assertThat(text)
        .contains("| first | 1 | 1 | 0 |", "| direct | first | no | 3/3 | 1/3 | - | not cited |");
  }

  @Test
  void shouldNotListAQuestionThatAlwaysPassed() {
    // given
    var passed = measured(result("direct", "Is it so in the EU?", true, "mica:1"));
    var three = List.of(passed, passed, passed);

    // when
    var text = new RepeatReport(KEY, three, three, "60000").text();

    // then
    assertThat(text)
        .contains("Every question passed each time.")
        .doesNotContain("| direct | first |");
  }

  @Test
  void shouldShowTheActsAndTokensOfAQuestionThatNamesNoJurisdiction() {
    // given
    var before = measured(result("direct", "Is it so?", true, "mica:1"));
    var both = measured(result("direct", "Is it so?", true, "mica:1", "psa:62-14(1)", "mica:2"));

    // when
    var text =
        new RepeatReport(
                KEY, List.of(before, before, before), List.of(before, both, before), "60000")
            .text();

    // then
    assertThat(text)
        .contains(
            "60000",
            "| direct | 3/3 | 3/3 | 1000 | 1000 | mica; mica; mica | mica; mica, psa; mica | - |");
  }

  @Test
  void shouldNotCountAQuestionNewToItsSetAsFailedBefore() {
    // given
    var again = measured(result("direct", "Is it so in the EU?", true, "mica:1"));
    var added = measured(result("deciding", "Is it so in the US?", true, "genius:1"));

    // when
    var text = new RepeatReport(KEY, List.of(again), List.of(again, added), "60000").text();

    // then
    assertThat(text).contains("| first | 2 | 1 of 1 | 2 |");
  }

  @Test
  void shouldMarkATermOfOneJurisdiction() {
    // given
    var asked = measured(result("direct", "May an e-money token earn interest?", true, "mica:1"));

    // when
    var text = new RepeatReport(KEY, List.of(), List.of(asked), "60000").text();

    // then
    assertThat(text).contains("| direct | - | 1/1 | - | 1000 | - | mica | e-money |");
  }

  @Test
  void shouldCompareCostTokensAndTimeOfTheQuestionsAskedBothTimes() {
    // given
    var again = measured(result("direct", "Is it so in the EU?", true, "mica:1"));
    var added = measured(result("deciding", "Is it so in Japan?", true, "psa:1"));

    // when
    var text = new RepeatReport(KEY, List.of(again), List.of(again, added), "60000").text();

    // then
    assertThat(text)
        .contains(
            "| Questions passed | 1/1 (100%) | 1/1 (100%) |",
            "| Cost per question (USD, without the judge) | 0.0200 | 0.0200 |",
            "| Tokens, median | 1000 | 1000 |",
            "| Time, median | 4.0 s | 4.0 s |");
  }

  @Test
  void shouldShowAQuestionThatWasNotAskedBeforeInATableOfItsOwn() {
    // given
    var found = measured(result("deciding", "Is it so in Japan?", true, "psa:1"));
    var notFound = measured(result("deciding", "Is it so in Japan?", false));

    // when
    var text = new RepeatReport(KEY, List.of(), List.of(found, notFound, found), "60000").text();

    // then
    assertThat(text)
        .contains(
            "| deciding | second-provision | yes | 2/3 | psa; none; psa | 0.0200 | 1000 | not cited |");
  }
}
