package com.agentlab.regulation.test.eval;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.joining;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.test.support.SavedRun;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;

record RepeatedRuns(List<SavedRun> before, List<SavedRun> after) {

  private static final String NONE = "-";
  private static final Pattern TOKEN_LIMIT = Pattern.compile("tokenBudget=(\\d+)");

  static RepeatedRuns of(List<Path> before, List<Path> after, EvalDataset dataset) {
    var places =
        Stream.concat(before.stream(), after.stream())
            .map(folder -> folder.toAbsolutePath().normalize())
            .toList();
    if (places.stream().distinct().count() < places.size()) {
      throw new IllegalArgumentException(
          "A run is named twice in " + Stream.concat(before.stream(), after.stream()).toList());
    }
    var runs = new RepeatedRuns(alike(before, dataset), alike(after, dataset));
    runs.requireOneVariant();
    runs.requireTheEarlierQuestions(dataset);
    return runs;
  }

  static List<EvalCase> asked(SavedRun run, EvalDataset dataset) {
    var missing = run.missing(dataset);
    return dataset.cases().stream().filter(evalCase -> !missing.contains(evalCase)).toList();
  }

  String introduction() {
    var about = after.getFirst().about();
    return """
    # Answers before and after a change

    Written by `./gradlew :agents:regulation:reportRuns` from saved runs; do not edit. The \
    variant `%s` answered with %s. A question counts as passed when it passed in more than half \
    of its results. Acts held before: %s. Acts held now: %s. \
    Runs from before: %s. The prompt or other settings may \
    have changed too, so a difference need not come from the acts. The \
    [README](../README.md#evals) says how a question passes.\
    """
        .formatted(about.variant(), about.model(), acts(before), acts(after), names(before));
  }

  String tokenLimit() {
    var answers = after.getFirst().about().settings().getOrDefault("answers", "");
    var limit = TOKEN_LIMIT.matcher(answers);
    return limit.find() ? limit.group(1) : NONE;
  }

  private void requireOneVariant() {
    var now = after.getFirst().about();
    before.stream()
        .filter(run -> !madeWith(run.about()).equals(madeWith(now)))
        .findFirst()
        .ifPresent(run -> {
          throw new IllegalArgumentException(
              "The run in %s was made with %s, the later ones with %s"
                  .formatted(run.folder(), madeWith(run.about()), madeWith(now)));
        });
  }

  private void requireTheEarlierQuestions(EvalDataset dataset) {
    var later = after.stream().flatMap(run -> asked(run, dataset).stream()).toList();
    var lacking =
        before.stream()
            .flatMap(run -> asked(run, dataset).stream())
            .distinct()
            .filter(question -> !later.contains(question))
            .map(EvalCase::id)
            .toList();
    if (!lacking.isEmpty()) {
      throw new IllegalArgumentException(
          "The later runs lack questions of the earlier ones: " + lacking);
    }
  }

  private static void requireNoError(SavedRun run, EvalDataset dataset) {
    var open = run.endedInError(dataset).stream().map(EvalCase::id).toList();
    if (!open.isEmpty()) {
      throw new IllegalArgumentException(
          "The questions %s of the run in %s ended in an error; go on with that run"
              .formatted(open, run.folder()));
    }
  }

  private static String names(List<SavedRun> runs) {
    return runs.isEmpty()
        ? NONE
        : runs.stream().map(run -> run.folder().getFileName().toString()).collect(joining(", "));
  }

  private static String madeWith(SavedRun.About about) {
    return about.variant() + " on " + about.model();
  }

  private static String acts(List<SavedRun> runs) {
    return runs.isEmpty() ? NONE : runs.getFirst().about().settings().getOrDefault("acts", NONE);
  }

  private static List<SavedRun> alike(List<Path> folders, EvalDataset dataset) {
    var runs = folders.stream().map(SavedRun::new).toList();
    runs.stream()
        .filter(run -> !run.isStarted())
        .findFirst()
        .ifPresent(run -> {
          throw new IllegalArgumentException("No saved run in " + run.folder());
        });
    for (var run : runs) {
      var differences = run.differences(runs.getFirst().about());
      if (!differences.isEmpty()) {
        throw new IllegalArgumentException(
            "The run in %s does not belong to the others: %s"
                .formatted(run.folder(), String.join("; ", differences)));
      }
    }
    runs.forEach(run -> requireNoError(run, dataset));
    requireTheSameNumber(runs, dataset);
    return runs;
  }

  private static void requireTheSameNumber(List<SavedRun> runs, EvalDataset dataset) {
    var results =
        runs.stream()
            .flatMap(run -> asked(run, dataset).stream())
            .collect(groupingBy(EvalCase::id, TreeMap::new, counting()));
    var most = results.values().stream().mapToLong(Long::longValue).max().orElse(0);
    var fewer =
        results.entrySet().stream()
            .filter(question -> question.getValue() < most)
            .map(Map.Entry::toString)
            .collect(joining(", "));
    if (!fewer.isEmpty()) {
      throw new IllegalArgumentException(
          "Every question needs the same number of results, %d here, but these have fewer: {%s}"
              .formatted(most, fewer));
    }
  }
}
