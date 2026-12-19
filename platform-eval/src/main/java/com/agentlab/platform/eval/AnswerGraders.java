package com.agentlab.platform.eval;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

public enum AnswerGraders implements Grader {
  OUTCOME {
    @Override
    public Optional<String> failure(EvalCase evalCase, CaseRun run) {
      return evalCase.outcome().equals(run.outcome())
          ? Optional.empty()
          : Optional.of(
              "outcome: expected %s, got %s".formatted(evalCase.outcome(), run.outcome()));
    }
  },
  SCHEMA {
    @Override
    public Optional<String> failure(EvalCase evalCase, CaseRun run) {
      if (!run.answered()) {
        return Optional.empty();
      }
      var answer = run.answer();
      if (answer == null || answer.isBlank()) {
        return Optional.of("schema: the answer is blank");
      }
      return run.citations().isEmpty()
          ? Optional.of("schema: the answer cites no source")
          : Optional.empty();
    }
  },
  CITATIONS {
    @Override
    public Optional<String> failure(EvalCase evalCase, CaseRun run) {
      return run.citations().stream()
          .filter(citation -> citation < 0 || citation >= run.sources().size())
          .findFirst()
          .map(citation ->
              "citations: citation %d resolves to no source of %d"
                  .formatted(citation, run.sources().size()));
    }
  },
  FACTS {
    @Override
    public Optional<String> failure(EvalCase evalCase, CaseRun run) {
      var answer = lower(run);
      var missing =
          evalCase.facts().stream()
              .filter(fact -> !answer.contains(fact.toLowerCase(Locale.ROOT)))
              .collect(Collectors.joining(", "));
      return missing.isEmpty() ? Optional.empty() : Optional.of("facts: missing " + missing);
    }
  },
  KNOWN_BAD {
    @Override
    public Optional<String> failure(EvalCase evalCase, CaseRun run) {
      var answer = lower(run);
      var found =
          evalCase.knownBad().stream()
              .filter(text -> answer.contains(text.toLowerCase(Locale.ROOT)))
              .map("\"%s\""::formatted)
              .collect(Collectors.joining(", "));
      return found.isEmpty()
          ? Optional.empty()
          : Optional.of("known bad: the answer contains " + found);
    }
  },
  FORBIDDEN_CITATIONS {
    @Override
    public Optional<String> failure(EvalCase evalCase, CaseRun run) {
      var cited =
          run.citations().stream()
              .distinct()
              .filter(evalCase.forbiddenCitations()::contains)
              .map(String::valueOf)
              .collect(Collectors.joining(", "));
      return cited.isEmpty()
          ? Optional.empty()
          : Optional.of("forbidden citations: the answer cites " + cited);
    }
  };

  private static String lower(CaseRun run) {
    var answer = run.answer();
    return answer == null ? "" : answer.toLowerCase(Locale.ROOT);
  }
}
