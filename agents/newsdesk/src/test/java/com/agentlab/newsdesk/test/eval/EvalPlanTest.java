package com.agentlab.newsdesk.test.eval;

import static com.agentlab.newsdesk.domain.digest.Variant.CHAIN;
import static com.agentlab.newsdesk.domain.digest.Variant.ROUTE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalDatasets;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class EvalPlanTest {

  private static final String CORPUS = "/corpus";

  @Test
  void shouldRunEveryVariantOnTheFixtureDaysByDefault() {
    // when
    var plan = EvalPlan.of(List.of(), CORPUS);

    // then
    assertThat(plan)
        .isEqualTo(
            new EvalPlan(
                Path.of("evals/fixture-days.yaml"),
                Path.of("evals/fixture-days-results.md"),
                Path.of("build/eval-transcripts"),
                "fixture-days",
                List.of(Variant.values())));
  }

  @Test
  void shouldKeepToTheFixtureDaysWhenOnlyVariantsAreNamed() {
    // when
    var plan = EvalPlan.of(List.of("chain", "route"), CORPUS);

    // then
    assertThat(plan)
        .isEqualTo(
            new EvalPlan(
                Path.of("evals/fixture-days.yaml"),
                Path.of("evals/fixture-days-results.md"),
                Path.of("build/eval-transcripts"),
                "fixture-days",
                List.of(CHAIN, ROUTE)));
  }

  @Test
  void shouldRunTheDevelopmentDayFromTheCorpusFolder() {
    // when
    var plan = EvalPlan.of(List.of("development-day", "chain"), CORPUS);

    // then
    assertThat(plan)
        .isEqualTo(
            new EvalPlan(
                Path.of("evals/development-day.yaml"),
                Path.of("evals/development-day-results.md"),
                Path.of("build/eval-transcripts/development-day"),
                CORPUS,
                List.of(CHAIN)));
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", " "})
  void shouldRefuseTheDevelopmentDayWithoutACorpusFolder(String corpus) {
    // given
    var arguments = List.of("development-day");

    // when/then
    assertThatThrownBy(() -> EvalPlan.of(arguments, corpus))
        .isInstanceOf(DaysRefusedException.class)
        .hasMessage(
            "The eval did not start, its days have problems:\n"
                + "development-day: set NEWSDESK_CORPUS_DIR to the corpus folder that holds it");
  }

  @Test
  void shouldCapARunOnTheDevelopmentDayAtThreeDollars() {
    // when
    var dataset = EvalDatasets.load(EvalPlan.of(List.of("development-day"), CORPUS).dataset());

    // then
    assertThat(dataset)
        .returns(new BigDecimal("3.00"), EvalDataset::costCapUsd)
        .returns(
            List.of("2026-12-19"), days -> days.cases().stream().map(EvalCase::question).toList());
  }
}
