package com.agentlab.platform.eval;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;

public final class EvalDatasets {

  private static final YAMLMapper YAML =
      YAMLMapper.builder()
          .propertyNamingStrategy(PropertyNamingStrategies.KEBAB_CASE)
          .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
          .enable(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
          .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
          .build();

  private EvalDatasets() {}

  public static EvalDataset load(Path path) {
    EvalDataset dataset;
    try {
      var text = Files.readString(path);
      var tree = YAML.readTree(text);
      if (tree.has("judge") && tree.get("judge").isNull()) {
        throw new IllegalArgumentException(
            "Eval dataset %s: judge model is missing".formatted(tree.path("agent").asString("")));
      }
      dataset = YAML.readValue(text, EvalDataset.class);
    } catch (IOException | JacksonException e) {
      throw new IllegalArgumentException(
          "Cannot read eval dataset %s: %s".formatted(path, e.getMessage()), e);
    }
    validate(dataset);
    return dataset;
  }

  private static void validate(EvalDataset dataset) {
    if (dataset.gate() == null) {
      throw new IllegalArgumentException(
          "Eval dataset %s: gate is missing".formatted(dataset.agent()));
    }
    if (dataset.threshold() <= 0 || dataset.threshold() > 1) {
      throw new IllegalArgumentException(
          "Eval dataset %s: threshold must be above 0 and at most 1, was %s"
              .formatted(dataset.agent(), dataset.threshold()));
    }
    if (dataset.costCapUsd() == null) {
      throw new IllegalArgumentException(
          "Eval dataset %s: cost-cap-usd is missing".formatted(dataset.agent()));
    }
    if (dataset.costCapUsd().signum() <= 0) {
      throw new IllegalArgumentException(
          "Eval dataset %s: cost-cap-usd must be above 0, was %s"
              .formatted(dataset.agent(), dataset.costCapUsd().toPlainString()));
    }
    validateJudge(dataset);
    var ids = new HashSet<String>();
    for (var evalCase : dataset.cases()) {
      if (!ids.add(evalCase.id())) {
        throw invalid(evalCase, "duplicate ID");
      }
      if (evalCase.question() == null || evalCase.question().isBlank()) {
        throw invalid(evalCase, "question is blank");
      }
      if (evalCase.outcome() == null || evalCase.outcome().isBlank()) {
        throw invalid(evalCase, "outcome is missing");
      }
    }
  }

  private static void validateJudge(EvalDataset dataset) {
    var judge = dataset.judge();
    if (judge == null) {
      return;
    }
    if (judge.model() == null || judge.model().isBlank()) {
      throw new IllegalArgumentException(
          "Eval dataset %s: judge model is missing".formatted(dataset.agent()));
    }
    if (judge.prompt() == null || judge.prompt().isBlank()) {
      throw new IllegalArgumentException(
          "Eval dataset %s: judge prompt is missing".formatted(dataset.agent()));
    }
    if (judge.model().equals(dataset.gate().model())) {
      throw new IllegalArgumentException(
          "Eval dataset %s: the judge must run on a different model than the gated %s (AG-E6)"
              .formatted(dataset.agent(), dataset.gate().model()));
    }
  }

  private static IllegalArgumentException invalid(EvalCase evalCase, String reason) {
    return new IllegalArgumentException("Eval case %s: %s".formatted(evalCase.id(), reason));
  }
}
