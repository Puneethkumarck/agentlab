package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.EvalDataset;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public record EarlierMessages(Map<String, List<Line>> threads) {

  private static final YAMLMapper YAML =
      YAMLMapper.builder().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

  public record Line(String from, String text) {}

  public EarlierMessages {
    threads = Map.copyOf(threads);
  }

  public static EarlierMessages load(Path file) {
    try {
      return YAML.readValue(Files.readString(file), EarlierMessages.class);
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot read the threads in " + file, failure);
    }
  }

  public List<Line> before(String id) {
    return threads.getOrDefault(id, List.of());
  }

  public List<String> withoutCase(EvalDataset dataset) {
    return threads.keySet().stream()
        .filter(id -> dataset.cases().stream().noneMatch(one -> one.id().equals(id)))
        .sorted()
        .toList();
  }
}
