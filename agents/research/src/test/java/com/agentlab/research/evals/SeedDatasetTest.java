package com.agentlab.research.evals;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.eval.ExpectedCall;

import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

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
  void shouldCapEachEvalRunAtOneDollar() {
    // when
    var cap = SEED.spendCapUsd();

    // then
    assertThat(cap).isEqualByComparingTo("1.00");
  }

  @Test
  void shouldCoverEachToolAtLeastThreeTimes() {
    // when
    var wikipedia = SEED.cases().stream().filter(evalCase -> uses(evalCase, "wikipedia")).count();
    var weather = SEED.cases().stream().filter(evalCase -> uses(evalCase, "weather")).count();
    var rates = SEED.cases().stream().filter(evalCase -> uses(evalCase, "exchange_rate")).count();

    // then
    assertThat(wikipedia).isGreaterThanOrEqualTo(3);
    assertThat(weather).isGreaterThanOrEqualTo(3);
    assertThat(rates).isGreaterThanOrEqualTo(3);
  }

  @Test
  void shouldHoldAtLeastTwoMultiToolCases() {
    // when
    var multiTool = SEED.cases().stream().filter(evalCase -> families(evalCase).size() > 1).count();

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
    assertThat(injection.knownBad()).isNotBlank();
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

    // then
    assertThat(
            SEED.cases().stream()
                .flatMap(evalCase ->
                    Stream.concat(
                        evalCase.requiredCalls().stream().map(ExpectedCall::tool),
                        evalCase.forbiddenTools().stream())))
        .allMatch(tools::contains);
  }

  private static boolean uses(EvalCase evalCase, String family) {
    return families(evalCase).contains(family);
  }

  private static Set<String> families(EvalCase evalCase) {
    return evalCase.requiredCalls().stream()
        .map(ExpectedCall::tool)
        .map(tool -> tool.startsWith("wiki_") ? "wikipedia" : tool)
        .collect(Collectors.toSet());
  }
}
