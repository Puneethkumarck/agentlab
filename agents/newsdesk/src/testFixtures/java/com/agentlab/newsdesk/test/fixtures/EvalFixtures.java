package com.agentlab.newsdesk.test.fixtures;

import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.DATE;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.sheet;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.test.eval.DigestAnswer;
import com.agentlab.newsdesk.test.eval.DigestAnswer.StoryAnswer;
import com.agentlab.newsdesk.test.eval.LabelledDay;
import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseResult.ModelSwitch;
import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.run.TokenUsage;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class EvalFixtures {

  public static final String PINNED = "claude-opus-5-5";
  public static final EvalCase DAY = dayCase(DATE.toString(), RunOutcome.ANSWERED);
  public static final CaseRun NOTHING_FOUND = run(RunOutcome.NOT_FOUND.name(), null);

  public static EvalCase dayCase(String question, RunOutcome outcome, Integer... forbidden) {
    return new EvalCase(
        question,
        question,
        outcome.name(),
        null,
        null,
        null,
        null,
        false,
        null,
        List.of(forbidden),
        null);
  }

  public static EvalDataset datasetOf(EvalCase... cases) {
    return new EvalDataset(
        "newsdesk",
        0.8,
        BigDecimal.ONE,
        new EvalDataset.Gate(PINNED, "chain"),
        null,
        List.of(cases));
  }

  public static EvalDataset only(EvalDataset dataset, String... ids) {
    var wanted = List.of(ids);
    return new EvalDataset(
        dataset.agent(),
        dataset.threshold(),
        dataset.costCapUsd(),
        dataset.gate(),
        dataset.judge(),
        dataset.cases().stream().filter(evalCase -> wanted.contains(evalCase.id())).toList());
  }

  public static Map<String, LabelledDay> labelled(String... marks) {
    return Map.of(DAY.question(), new LabelledDay(dayOf(marks.length), sheet(marks).labels()));
  }

  public static StoryAnswer storyIn(Category category, Integer... items) {
    return new StoryAnswer(category.name(), DigestFixtures.SUMMARY, List.of(items));
  }

  public static CaseRun citing(Integer... items) {
    return digestOf(storyIn(Category.BUSINESS, items));
  }

  public static CaseRun digestOf(StoryAnswer... stories) {
    return run(RunOutcome.ANSWERED.name(), new DigestAnswer(Arrays.asList(stories)));
  }

  public static CaseResult result(
      String question, long millis, String cost, boolean passed, Map<String, Double> metrics) {
    return result(question, millis, cost, passed, metrics, null);
  }

  public static CaseResult result(
      String question,
      long millis,
      String cost,
      boolean passed,
      Map<String, Double> metrics,
      @Nullable ModelSwitch modelSwitch) {
    var run =
        new CaseRun(
            RunOutcome.ANSWERED.name(),
            null,
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(PINNED),
            new TokenUsage(100, 10, millis, 2 * millis),
            new BigDecimal(cost),
            Duration.ofMillis(millis));
    return new CaseResult(
        dayCase(question, RunOutcome.ANSWERED),
        run,
        passed ? List.of() : List.of("failed"),
        null,
        metrics,
        modelSwitch);
  }

  private static CaseRun run(String outcome, @Nullable DigestAnswer answer) {
    return new CaseRun(
        outcome,
        answer == null ? null : answer.toJson(),
        answer == null ? List.of() : answer.citedItems(),
        List.of(),
        List.of(),
        List.of(),
        List.of(PINNED),
        TokenUsage.NONE,
        BigDecimal.ZERO,
        Duration.ZERO);
  }
}
