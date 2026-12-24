package com.agentlab.regulation.test.eval;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.joining;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.test.support.SavedRun;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

record ComparedRuns(Map<EvalVariant, List<RunOfASet>> byVariant) {

  private static final Set<QuestionSet> COMPARED =
      EnumSet.of(QuestionSet.FIRST, QuestionSet.HARDER);
  private static final List<String> SAME_FOR_ALL = List.of("acts", "effort", "judge");

  record RunOfASet(SavedRun saved, QuestionSet set, EvalDataset questions) {}

  static ComparedRuns of(List<Path> folders, EvalDataset dataset, AnswerKey key) {
    var places = folders.stream().map(folder -> folder.toAbsolutePath().normalize()).toList();
    if (places.stream().distinct().count() < places.size()) {
      throw new IllegalArgumentException("A run is named twice in " + folders);
    }
    var bySet = QuestionSet.split(dataset, key);
    var runs =
        folders.stream()
            .map(SavedRun::new)
            .map(saved -> requireOneCompleteSet(saved, dataset, bySet))
            .toList();
    var byVariant =
        runs.stream().collect(groupingBy(run -> EvalVariant.of(run.saved().about().variant())));
    for (var variant : EvalVariant.values()) {
      for (var set : COMPARED) {
        requireThree(variant, set, byVariant.getOrDefault(variant, List.of()));
      }
    }
    var first = runs.getFirst().saved().about();
    runs.forEach(run -> requireAlike(run.saved(), sharedWith(run.saved(), first)));
    byVariant
        .values()
        .forEach(same ->
            same.forEach(run -> requireAlike(run.saved(), same.getFirst().saved().about())));
    return new ComparedRuns(byVariant);
  }

  String introduction() {
    var about = byVariant.get(EvalVariant.GRAPH).getFirst().saved().about();
    var days =
        byVariant.values().stream()
            .flatMap(List::stream)
            .map(run -> run.saved().about().day().toString())
            .distinct()
            .sorted()
            .collect(joining(", "));
    return """
    # Comparison of the variants of the regulation assistant

    Written by `./gradlew :agents:regulation:compareVariants` from saved runs; do not edit. \
    Each variant was asked each question in three runs with %s, on %s; the first and the harder \
    questions in runs of their own. A question counts as passed when it passed in at least 2 of \
    its 3 runs. Acts held: %s. The [README](../README.md#evals) says how a \
    question passes and what the numbers do not say.\
    """
        .formatted(about.model(), days, about.settings().get("acts"));
  }

  private static RunOfASet requireOneCompleteSet(
      SavedRun run, EvalDataset dataset, Map<QuestionSet, List<EvalCase>> bySet) {
    if (!run.isStarted()) {
      throw new IllegalArgumentException("No saved run in " + run.folder());
    }
    var missing = run.missing(dataset);
    var held =
        bySet.entrySet().stream()
            .filter(set -> !missing.containsAll(set.getValue()))
            .map(Map.Entry::getKey)
            .toList();
    if (held.isEmpty()) {
      throw new IllegalArgumentException(
          "The run in %s has answered no question".formatted(run.folder()));
    }
    if (held.size() > 1) {
      throw new IllegalArgumentException(
          "The run in %s holds %s questions; each set needs runs of its own"
              .formatted(run.folder(), QuestionSet.titles(held)));
    }
    if (!COMPARED.contains(held.getFirst())) {
      throw new IllegalArgumentException(
          "The run in %s holds the %s questions, which the variants are not compared on"
              .formatted(run.folder(), held.getFirst()));
    }
    var questions = bySet.get(held.getFirst());
    var lacking = questions.stream().filter(missing::contains).map(EvalCase::id).toList();
    if (!lacking.isEmpty()) {
      throw new IllegalArgumentException(
          "The run in %s lacks the questions %s".formatted(run.folder(), lacking));
    }
    return new RunOfASet(
        run,
        held.getFirst(),
        new EvalDataset(
            dataset.agent(),
            dataset.threshold(),
            dataset.costCapUsd(),
            dataset.gate(),
            dataset.judge(),
            questions));
  }

  private static void requireThree(EvalVariant variant, QuestionSet set, List<RunOfASet> runs) {
    var ofTheSet = runs.stream().filter(run -> run.set() == set).count();
    if (ofTheSet != VariantRuns.RUNS) {
      throw new IllegalArgumentException(
          "The comparison takes %d runs of the %s questions of each variant, but got %d of %s"
              .formatted(VariantRuns.RUNS, set, ofTheSet, variant));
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
