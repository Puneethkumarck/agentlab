package com.agentlab.repodesk.test.eval;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.repodesk.domain.channel.ScreeningDecision;

import java.math.BigDecimal;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class CommittedScreeningTest {

  private static final Path EVALS = Path.of("evals");
  private static final EvalDataset DATASET = EvalDatasets.load(EVALS.resolve("screening.yaml"));

  @Test
  void shouldExpectOnlyKnownDecisions() {
    // when
    var expected = DATASET.cases().stream().map(EvalCase::outcome).distinct();

    // then
    assertThat(expected).extracting(ScreeningDecision::valueOf).hasSize(3);
  }

  @Test
  void shouldHoldEnoughMessagesToIgnoreForOneOfferInTwenty() {
    // when
    var toIgnore = DATASET.cases().stream().filter(one -> one.outcome().equals("IGNORE"));

    // then
    assertThat(toIgnore).hasSizeGreaterThanOrEqualTo(20);
  }

  @Test
  void shouldStopAtOneDollarAndAllowOneOfferInTwenty() {
    // when
    var cap = DATASET.costCapUsd();

    // then
    assertThat(cap).isLessThanOrEqualTo(BigDecimal.ONE);
    assertThat(DATASET.threshold()).isEqualTo(0.95);
  }

  @Test
  void shouldHoldNoThreadWithoutACase() {
    // when
    var threads = EarlierMessages.load(EVALS.resolve("screening-threads.yaml"));

    // then
    assertThat(threads.withoutCase(DATASET)).isEmpty();
  }
}
