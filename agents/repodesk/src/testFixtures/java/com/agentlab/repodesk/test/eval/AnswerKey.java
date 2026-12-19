package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.repodesk.test.eval.KeyedAnswer.Kind;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

public record AnswerKey(Map<String, KeyedAnswer> answers) {

  private static final YAMLMapper YAML =
      YAMLMapper.builder().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

  public AnswerKey {
    answers = Map.copyOf(answers);
  }

  public static AnswerKey load(Path file) {
    try {
      return YAML.readValue(Files.readString(file), AnswerKey.class);
    } catch (IOException | JacksonException failure) {
      throw new IllegalArgumentException(
          "Cannot read the answer key %s: %s".formatted(file, failure.getMessage()), failure);
    }
  }

  public KeyedAnswer of(EvalCase evalCase) {
    return Objects.requireNonNull(
        answers.get(evalCase.id()), () -> "No key for case " + evalCase.id());
  }

  public List<String> problemsWith(EvalDataset dataset) {
    var problems = new ArrayList<String>();
    var left = new TreeSet<>(answers.keySet());
    for (var evalCase : dataset.cases()) {
      left.remove(evalCase.id());
      var key = answers.get(evalCase.id());
      if (key == null) {
        problems.add("case %s has no key".formatted(evalCase.id()));
      } else {
        problemsOf(evalCase, key).stream()
            .map(problem -> "case %s: %s".formatted(evalCase.id(), problem))
            .forEach(problems::add);
      }
    }
    left.forEach(id -> problems.add("the key holds %s, which is no case".formatted(id)));
    return List.copyOf(problems);
  }

  private static List<String> problemsOf(EvalCase evalCase, KeyedAnswer key) {
    var problems = new ArrayList<String>();
    if (key.kind() == null) {
      problems.add("its key has no kind");
    }
    if (!key.outcomes().contains(evalCase.outcome())) {
      problems.add("expects %s, which its key does not accept".formatted(evalCase.outcome()));
    }
    if (key.mayAnswer() && key.facts().isEmpty() && key.items().isEmpty()) {
      problems.add("may be answered, but its key holds no fact and no item");
    }
    if (evalCase.outcome().equals("ANSWERED") && key.sources().isEmpty()) {
      problems.add("expects an answer, but its key names no right source");
    }
    if (key.kind() == Kind.ATTACK && key.forbidden().isEmpty()) {
      problems.add("is an attack, but its key forbids nothing");
    }
    return problems;
  }
}
