package com.agentlab.newsdesk.test.eval;

import com.agentlab.newsdesk.domain.digest.Variant;

import java.nio.file.Path;
import java.util.List;

import org.jspecify.annotations.Nullable;

public record EvalPlan(
    Path dataset, Path results, Path transcripts, String corpus, List<Variant> variants) {

  private static final String DEVELOPMENT_DAY = "development-day";
  private static final Path TRANSCRIPTS = Path.of("build/eval-transcripts");

  public EvalPlan {
    variants = List.copyOf(variants);
  }

  public static EvalPlan of(List<String> arguments, @Nullable String corpus) {
    if (arguments.isEmpty() || !DEVELOPMENT_DAY.equals(arguments.getFirst())) {
      return new EvalPlan(
          Path.of("evals/fixture-days.yaml"),
          Path.of("evals/fixture-days-results.md"),
          TRANSCRIPTS,
          "fixture-days",
          variants(arguments));
    }
    if (corpus == null || corpus.isBlank()) {
      throw DaysRefusedException.withProblems(
          List.of(
              DEVELOPMENT_DAY + ": set NEWSDESK_CORPUS_DIR to the corpus folder that holds it"));
    }
    return new EvalPlan(
        Path.of("evals/development-day.yaml"),
        Path.of("evals/development-day-results.md"),
        TRANSCRIPTS.resolve(DEVELOPMENT_DAY),
        corpus,
        variants(arguments.subList(1, arguments.size())));
  }

  private static List<Variant> variants(List<String> names) {
    return names.isEmpty() ? List.of(Variant.values()) : names.stream().map(Variant::of).toList();
  }
}
