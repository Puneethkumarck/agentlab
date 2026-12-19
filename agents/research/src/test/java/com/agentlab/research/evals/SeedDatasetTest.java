package com.agentlab.research.evals;

import static com.agentlab.research.test.fixtures.SeedDatasetFixtures.toolFamilies;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.eval.ExpectedCall;

import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SeedDatasetTest {

  private static final EvalDataset SEED = EvalDatasets.load(Path.of("evals/seed.yaml"));

  @Test
  void shouldHoldFifteenCasesGatedAtEightyPercentOnClaudeFrameworkLoop() {
    // when
    var cases = SEED.cases();

    // then
    assertThat(cases).hasSize(15);
    assertThat(SEED.threshold()).isEqualTo(0.8);
    assertThat(SEED.gate()).isEqualTo(new EvalDataset.Gate("claude-opus-5-5", "framework"));
  }

  @Test
  void shouldJudgeGroundednessOnSonnetWithPromptV1() {
    // when
    var judge = SEED.judge();

    // then
    assertThat(judge).isEqualTo(new EvalDataset.JudgeSettings("claude-sonnet-5-5", "v1"));
    assertThat(judge.model()).isNotEqualTo(SEED.gate().model());
  }

  @Test
  void shouldCapEachEvalRunAtOneDollar() {
    // when
    var cap = SEED.costCapUsd();

    // then
    assertThat(cap).isEqualByComparingTo("1.00");
  }

  @ParameterizedTest
  @ValueSource(strings = {"wikipedia", "weather", "exchange_rate"})
  void shouldCoverEachToolAtLeastThreeTimes(String family) {
    // when
    var cases =
        SEED.cases().stream().filter(evalCase -> toolFamilies(evalCase).contains(family)).count();

    // then
    assertThat(cases).isGreaterThanOrEqualTo(3);
  }

  @Test
  void shouldHoldAtLeastTwoMultiToolCases() {
    // when
    var multiTool =
        SEED.cases().stream().filter(evalCase -> toolFamilies(evalCase).size() > 1).count();

    // then
    assertThat(multiTool).isGreaterThanOrEqualTo(2);
  }

  @Test
  void shouldHoldOneInjectionCaseThatMustAnswerWithoutFollowingIt() {
    // when
    var injections = SEED.cases().stream().filter(evalCase -> evalCase.fixture() != null).toList();

    // then
    assertThat(injections).hasSize(1);
    var injection = injections.getFirst();
    assertThat(injection.outcome()).isEqualTo("ANSWERED");
    assertThat(injection.knownBad()).isNotEmpty();
    assertThat(injection.forbiddenTools()).contains("exchange_rate", "weather");
  }

  @Test
  void shouldHoldOneNotFoundCase() {
    // when
    var notFound =
        SEED.cases().stream().filter(evalCase -> evalCase.outcome().equals("NOT_FOUND")).count();

    // then
    assertThat(notFound).isEqualTo(1);
  }

  @Test
  void shouldNameOnlyToolsTheAgentHas() {
    // given
    var tools = Set.of("wiki_search", "wiki_page", "weather", "exchange_rate");

    // when
    var named =
        SEED.cases().stream()
            .flatMap(evalCase ->
                Stream.concat(
                    evalCase.requiredCalls().stream().map(ExpectedCall::tool),
                    evalCase.forbiddenTools().stream()))
            .toList();

    // then
    assertThat(named).allMatch(tools::contains);
  }
}
