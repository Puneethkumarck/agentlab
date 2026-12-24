package com.agentlab.regulation.test.fixtures;

import static com.agentlab.regulation.test.fixtures.EvalFixtures.evalCase;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.keyed;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.nearMiss;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.overReferences;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.SourceEvidence;
import com.agentlab.platform.eval.ToolCall;
import com.agentlab.platform.eval.test.support.SavedRun;
import com.agentlab.platform.run.TokenUsage;
import com.agentlab.regulation.test.eval.AnswerKey;
import com.agentlab.regulation.test.eval.EvalVariant;
import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;
import com.agentlab.regulation.test.eval.MeasuredRun;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class ComparisonFixtures {

  public static final AnswerKey KEY =
      new AnswerKey(
          Map.of(
              "direct", keyed(Kind.DIRECT, false, "lantern:1"),
              "deciding", keyed(Kind.SECOND_PROVISION, true, "lantern:2"),
              "far", overReferences("lantern:3", true, "lantern:1", "lantern:2", "lantern:3"),
              "near", nearMiss("lantern:4", "lantern:5")));
  public static final Map<String, String> SETTINGS =
      Map.of("answers", "v1", "effort", "medium", "judge", "sonnet", "acts", "lantern 2026-01-31");

  private static final List<String> LANTERN_QUESTIONS =
      List.of(
          "What does a keeper do before the sale?",
          "What does the record of a keeper show?",
          "May a keeper pay interest on e-money tokens?",
          "Who keeps the record of a seller from far away?",
          "What does a seller in Japan do before the sale?");
  private static final List<String> LANTERN_IDS =
      List.of("before-sale", "record", "interest", "seller-far-away", "bell-before-sale");
  private static final int FIRST = 3;
  private static final int WITH_HARDER = 4;

  @SafeVarargs
  public static List<EvalReport> runs(EvalVariant variant, List<String>... passedInEach) {
    return Stream.of(List.of("direct", "deciding"), List.of("far", "near"))
        .flatMap(asked -> Stream.of(passedInEach).map(passed -> report(variant, asked, passed)))
        .toList();
  }

  public static List<Path> threeSavedRunsOfEachVariant(Path directory) {
    return threeSavedRunsOfEachVariant(directory, SETTINGS);
  }

  public static List<Path> threeSavedRunsOfEachVariant(
      Path directory, Map<String, String> settings) {
    return Stream.of(EvalVariant.values())
        .flatMap(variant ->
            Stream.concat(
                IntStream.rangeClosed(1, 3)
                    .mapToObj(run ->
                        savedRun(directory.resolve(variant + "-" + run), variant, settings, FIRST)),
                IntStream.rangeClosed(1, 3)
                    .mapToObj(run ->
                        savedRunOfTheHarder(
                            directory.resolve(variant + "-harder-" + run), variant, settings))))
        .toList();
  }

  public static List<Path> threeSavedRuns(
      Path directory, Map<String, String> settings, int questions) {
    return IntStream.rangeClosed(1, 3)
        .mapToObj(run ->
            savedRun(directory.resolve("run-" + run), EvalVariant.GRAPH, settings, questions))
        .toList();
  }

  public static void endedInAnError(Path folder) {
    var run = asked(EvalVariant.GRAPH);
    var failed =
        new CaseRun(
            SavedRun.ERROR,
            null,
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            run.models(),
            run.usage(),
            run.cost(),
            run.latency());
    var question = result(LANTERN_IDS.get(1), LANTERN_QUESTIONS.get(1), false).evalCase();
    new SavedRun(folder).save(new CaseResult(question, failed, List.of("error")));
  }

  public static Map<String, String> withJapan() {
    var settings = new HashMap<>(SETTINGS);
    settings.put("acts", "lantern 2026-01-31, bell 2026-01-31");
    settings.put("answers", "v2");
    return settings;
  }

  public static MeasuredRun measured(CaseResult result) {
    return new MeasuredRun(
        "a-run",
        LocalDate.parse("2026-12-24"),
        new EvalReport("regulation", "claude-opus-5-5", "graph", List.of(result)),
        new BigDecimal("0.02"));
  }

  public static CaseResult result(
      String id, String question, boolean passed, String... provisions) {
    var run = asked(EvalVariant.GRAPH);
    return new CaseResult(
        new EvalCase(id, question, "ANSWERED", null, null, null, null, false, null, null, null),
        new CaseRun(
            run.outcome(),
            run.answer(),
            List.of(),
            IntStream.range(0, provisions.length)
                .mapToObj(index -> new SourceEvidence(index, provisions[index], "Text."))
                .toList(),
            run.toolCalls(),
            run.toolResults(),
            run.models(),
            run.usage(),
            run.cost(),
            run.latency()),
        passed ? List.of() : List.of("not cited"));
  }

  public static Path savedRunOfTheHarder(
      Path folder, EvalVariant variant, Map<String, String> settings) {
    return savedRunOf(
        "claude-opus-5-5", folder, variant, settings, IntStream.range(FIRST, WITH_HARDER));
  }

  public static Path savedRunOnJapan(
      Path folder, EvalVariant variant, Map<String, String> settings) {
    return savedRunOf(
        "claude-opus-5-5",
        folder,
        variant,
        settings,
        IntStream.range(WITH_HARDER, LANTERN_IDS.size()));
  }

  public static Path savedRun(
      Path folder, EvalVariant variant, Map<String, String> settings, int questions) {
    return savedRunOf("claude-opus-5-5", folder, variant, settings, IntStream.range(0, questions));
  }

  public static Path savedRunOf(
      String model,
      Path folder,
      EvalVariant variant,
      Map<String, String> settings,
      IntStream questions) {
    var about =
        new SavedRun.About(model, variant.toString(), settings, LocalDate.parse("2026-12-22"));
    var saved = SavedRun.start(folder, about);
    questions
        .mapToObj(index ->
            new CaseResult(
                new EvalCase(
                    LANTERN_IDS.get(index),
                    LANTERN_QUESTIONS.get(index),
                    "ANSWERED",
                    null,
                    null,
                    null,
                    null,
                    false,
                    null,
                    null,
                    null),
                asked(variant),
                List.of()))
        .forEach(saved::save);
    return folder;
  }

  private static EvalReport report(EvalVariant variant, List<String> asked, List<String> passed) {
    return new EvalReport(
        "regulation",
        "claude-opus-5-5",
        variant.toString(),
        asked.stream()
            .map(id ->
                new CaseResult(
                    evalCase(id, "ANSWERED"),
                    asked(variant),
                    passed.contains(id) ? List.of() : List.of("not cited")))
            .toList());
  }

  private static CaseRun asked(EvalVariant variant) {
    var calls =
        switch (variant) {
          case ONE_SEARCH -> List.<ToolCall>of();
          case SEARCH -> List.of(new ToolCall("search_provisions", Map.of()));
          case GRAPH, LANGGRAPH -> List.of(new ToolCall("look_up_term", Map.of()));
        };
    return new CaseRun(
        "ANSWERED",
        "A claim.",
        List.of(),
        List.of(),
        calls,
        List.of(),
        List.of("claude-opus-5-5"),
        new TokenUsage(700, 100, 150, 50),
        new BigDecimal("0.02"),
        Duration.ofSeconds(4));
  }
}
