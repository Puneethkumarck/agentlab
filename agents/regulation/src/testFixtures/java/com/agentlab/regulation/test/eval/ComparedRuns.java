package com.agentlab.regulation.test.eval;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.joining;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.test.support.SavedRun;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

record ComparedRuns(Map<EvalVariant, List<SavedRun>> byVariant) {

  private static final List<String> SAME_FOR_ALL = List.of("acts", "effort", "judge");

  static ComparedRuns of(List<Path> folders, EvalDataset dataset) {
    var places = folders.stream().map(folder -> folder.toAbsolutePath().normalize()).toList();
    if (places.stream().distinct().count() < places.size()) {
      throw new IllegalArgumentException("A run is named twice in " + folders);
    }
    var runs = folders.stream().map(SavedRun::new).toList();
    runs.forEach(run -> requireComplete(run, dataset));
    var byVariant = runs.stream().collect(groupingBy(run -> EvalVariant.of(run.about().variant())));
    byVariant.keySet().forEach(ComparedRuns::requireCompared);
    EvalVariant.COMPARED.forEach(
        variant -> requireThree(variant, byVariant.getOrDefault(variant, List.of()).size()));
    runs.forEach(run -> requireAlike(run, sharedWith(run, runs.getFirst().about())));
    byVariant
        .values()
        .forEach(same -> same.forEach(run -> requireAlike(run, same.getFirst().about())));
    return new ComparedRuns(byVariant);
  }

  String introduction() {
    var about = byVariant.get(EvalVariant.GRAPH).getFirst().about();
    var days =
        byVariant.values().stream()
            .flatMap(List::stream)
            .map(run -> run.about().day().toString())
            .distinct()
            .sorted()
            .collect(joining(", "));
    return """
    # Comparison of the variants of the regulation assistant

    Written by `./gradlew :agents:regulation:compareVariants` from saved runs; do not edit. \
    Three runs of each variant with %s, on %s. A question counts as passed when it passed in \
    at least 2 of the 3 runs. Acts held: %s. The [README](../README.md#evals) says how a \
    question passes and what the numbers do not say.\
    """
        .formatted(about.model(), days, about.settings().get("acts"));
  }

  private static void requireComplete(SavedRun run, EvalDataset dataset) {
    if (!run.isStarted()) {
      throw new IllegalArgumentException("No saved run in " + run.folder());
    }
    var missing = run.missing(dataset).stream().map(EvalCase::id).toList();
    if (!missing.isEmpty()) {
      throw new IllegalArgumentException(
          "The run in %s lacks the questions %s".formatted(run.folder(), missing));
    }
  }

  private static void requireCompared(EvalVariant variant) {
    if (!EvalVariant.COMPARED.contains(variant)) {
      throw new IllegalArgumentException(
          "The comparison takes no runs of %s, only of %s"
              .formatted(variant, EvalVariant.COMPARED));
    }
  }

  private static void requireThree(EvalVariant variant, int runs) {
    if (runs != ComparisonReport.RUNS) {
      throw new IllegalArgumentException(
          "The comparison takes %d runs of each variant, but got %d of %s"
              .formatted(ComparisonReport.RUNS, runs, variant));
    }
  }

  private static SavedRun.About sharedWith(SavedRun run, SavedRun.About first) {
    var settings = new HashMap<>(run.about().settings());
    settings.keySet().removeAll(SAME_FOR_ALL);
    first.settings().entrySet().stream()
        .filter(setting -> SAME_FOR_ALL.contains(setting.getKey()))
        .forEach(setting -> settings.put(setting.getKey(), setting.getValue()));
    return new SavedRun.About(first.model(), run.about().variant(), settings, first.day());
  }

  private static void requireAlike(SavedRun run, SavedRun.About other) {
    var differences = run.differences(other);
    if (!differences.isEmpty()) {
      throw new IllegalArgumentException(
          "The run in %s does not compare: %s"
              .formatted(run.folder(), String.join("; ", differences)));
    }
  }
}
