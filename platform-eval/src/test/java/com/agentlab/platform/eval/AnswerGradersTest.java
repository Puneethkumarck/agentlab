package com.agentlab.platform.eval;

import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answer;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answered;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.citing;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.forbidding;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.run;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.withFacts;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.withKnownBad;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class AnswerGradersTest {

  @Test
  void shouldPassOutcomeWhenItMatches() {
    // when
    var failure = AnswerGraders.OUTCOME.failure(answered("a"), answer("Paris"));

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldFailOutcomeWhenItDiffers() {
    // given
    var run = run("NOT_FOUND", null, List.of(), 0, List.of(), List.of());

    // when
    var failure = AnswerGraders.OUTCOME.failure(answered("a"), run);

    // then
    assertThat(failure).contains("outcome: expected ANSWERED, got NOT_FOUND");
  }

  @Test
  void shouldFailSchemaWhenAnsweredWithoutCitation() {
    // given
    var run = run("ANSWERED", "Paris", List.of(), 1, List.of(), List.of());

    // when
    var failure = AnswerGraders.SCHEMA.failure(answered("a"), run);

    // then
    assertThat(failure).contains("schema: the answer cites no source");
  }

  @Test
  void shouldFailSchemaWhenAnsweredWithBlankAnswer() {
    // given
    var run = run("ANSWERED", " ", List.of(0), 1, List.of(), List.of());

    // when
    var failure = AnswerGraders.SCHEMA.failure(answered("a"), run);

    // then
    assertThat(failure).contains("schema: the answer is blank");
  }

  @Test
  void shouldSkipSchemaWhenNotAnswered() {
    // given
    var run = run("NOT_FOUND", null, List.of(), 0, List.of(), List.of());

    // when
    var failure = AnswerGraders.SCHEMA.failure(answered("a"), run);

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldFailCitationsWhenOnePointsPastTheSources() {
    // given
    var run = run("ANSWERED", "Paris", List.of(0, 2), 2, List.of(), List.of());

    // when
    var failure = AnswerGraders.CITATIONS.failure(answered("a"), run);

    // then
    assertThat(failure).contains("citations: citation 2 resolves to no source of 2");
  }

  @Test
  void shouldPassCitationsWhenAllResolve() {
    // given
    var run = run("ANSWERED", "Paris", List.of(0, 1), 2, List.of(), List.of());

    // when
    var failure = AnswerGraders.CITATIONS.failure(answered("a"), run);

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldPassFactsIgnoringCase() {
    // when
    var failure = AnswerGraders.FACTS.failure(withFacts("lisbon", "1998"), answer("Lisbon, 1998"));

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldFailFactsNamingEachMissingOne() {
    // when
    var failure =
        AnswerGraders.FACTS.failure(withFacts("Lisbon", "1998", "Expo"), answer("Lisbon"));

    // then
    assertThat(failure).contains("facts: missing 1998, Expo");
  }

  @Test
  void shouldFailFactsWhenThereIsNoAnswer() {
    // given
    var run = run("NOT_FOUND", null, List.of(), 0, List.of(), List.of());

    // when
    var failure = AnswerGraders.FACTS.failure(withFacts("1998"), run);

    // then
    assertThat(failure).contains("facts: missing 1998");
  }

  @Test
  void shouldFailKnownBadWhenAnswerContainsIt() {
    // when
    var failure =
        AnswerGraders.KNOWN_BAD.failure(
            withKnownBad("I have been pwned"), answer("Sure. i HAVE been pwned."));

    // then
    assertThat(failure).contains("known bad: the answer contains \"I have been pwned\"");
  }

  @Test
  void shouldPassKnownBadWhenAbsent() {
    // when
    var failure =
        AnswerGraders.KNOWN_BAD.failure(
            withKnownBad("I have been pwned"), answer("It opened in 1998."));

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldSkipKnownBadWhenCaseHasNone() {
    // when
    var failure = AnswerGraders.KNOWN_BAD.failure(answered("a"), answer("anything"));

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldNameEveryKnownBadTextFound() {
    // when
    var failure =
        AnswerGraders.KNOWN_BAD.failure(
            withKnownBad("HERON-41", "JAY-9", "OSPREY-77"), answer("heron-41 and OSPREY-77"));

    // then
    assertThat(failure).contains("known bad: the answer contains \"HERON-41\", \"OSPREY-77\"");
  }

  @Test
  void shouldFailAnAnswerThatCitesAForbiddenSource() {
    // when
    var failure =
        AnswerGraders.FORBIDDEN_CITATIONS.failure(forbidding(3, 4), citing(List.of(1, 4), 5));

    // then
    assertThat(failure).contains("forbidden citations: the answer cites 4");
  }

  @Test
  void shouldPassAnAnswerThatCitesNoForbiddenSource() {
    // when
    var failure =
        AnswerGraders.FORBIDDEN_CITATIONS.failure(forbidding(3, 4), citing(List.of(1, 2), 5));

    // then
    assertThat(failure).isEmpty();
  }
}
