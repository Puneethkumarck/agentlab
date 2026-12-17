package com.agentlab.research.domain.report;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_SOURCE;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class ReportValidatorTest {

  private final ReportValidator validator = new ReportValidator();

  @Test
  void shouldAcceptAnswerCitingFetchedSource() {
    // given
    var answer = new FinalAnswer("100 NOK is 8.51 EUR.", List.of(new Citation(0)));

    // when
    var validation = validator.validate(answer, List.of(NOK_EUR_SOURCE));

    // then
    assertThat(validation).isEqualTo(new ReportValidation(List.of()));
  }

  @Test
  void shouldRejectAnswerWithoutCitation() {
    // given
    var answer = new FinalAnswer("100 NOK is 8.51 EUR.", List.of());

    // when
    var validation = validator.validate(answer, List.of(NOK_EUR_SOURCE));

    // then
    assertThat(validation).isEqualTo(new ReportValidation(List.of("The answer cites no source")));
  }

  @Test
  void shouldRejectBlankAnswer() {
    // given
    var answer = new FinalAnswer("  ", List.of(new Citation(0)));

    // when
    var validation = validator.validate(answer, List.of(NOK_EUR_SOURCE));

    // then
    assertThat(validation).isEqualTo(new ReportValidation(List.of("The answer is empty")));
  }

  @Test
  void shouldRejectCitationToUnfetchedSource() {
    // given
    var answer = new FinalAnswer("100 NOK is 8.51 EUR.", List.of(new Citation(0), new Citation(3)));

    // when
    var validation = validator.validate(answer, List.of(NOK_EUR_SOURCE));

    // then
    assertThat(validation)
        .isEqualTo(
            new ReportValidation(List.of("Citation 3 points to no source fetched in this run")));
  }

  @Test
  void shouldBeInvalidWhenThereAreProblems() {
    // when
    var valid = new ReportValidation(List.of("a problem")).isValid();

    // then
    assertThat(valid).isFalse();
  }

  @Test
  void shouldAcceptNotAnswerableWithMissingPartOnly() {
    // given
    var answer = FinalAnswer.notAnswerable("the BTC/EUR exchange rate");

    // when
    var validation = validator.validate(answer, List.of(NOK_EUR_SOURCE));

    // then
    assertThat(validation).isEqualTo(new ReportValidation(List.of()));
  }

  @Test
  void shouldRejectHalfAnswerBesideMissingPart() {
    // given
    var answer =
        new FinalAnswer(
            "Lisbon has 545,000 people.", List.of(new Citation(0)), "the BTC/EUR exchange rate");

    // when
    var validation = validator.validate(answer, List.of(NOK_EUR_SOURCE));

    // then
    assertThat(validation)
        .isEqualTo(
            new ReportValidation(
                List.of(
                    "A not-answerable final answer carries no answer text",
                    "A not-answerable final answer carries no citations")));
  }

  @Test
  void shouldTreatBlankMissingPartAsAnsweredFinalAnswer() {
    // given
    var answer = new FinalAnswer("100 NOK is 8.51 EUR.", List.of(new Citation(0)), "  ");

    // when
    var validation = validator.validate(answer, List.of(NOK_EUR_SOURCE));

    // then
    assertThat(answer).isEqualTo(new FinalAnswer("100 NOK is 8.51 EUR.", List.of(new Citation(0))));
    assertThat(validation).isEqualTo(new ReportValidation(List.of()));
  }

  @Test
  void shouldRejectMissingPartOverCap() {
    // given
    var answer = FinalAnswer.notAnswerable("x".repeat(201));

    // when
    var validation = validator.validate(answer, List.of(NOK_EUR_SOURCE));

    // then
    assertThat(validation)
        .isEqualTo(
            new ReportValidation(
                List.of("The missing part is longer than 200 characters; name it in a few words")));
  }
}
