package com.agentlab.platform.eval.test.support;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseResult;

import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;

@NoArgsConstructor(access = PRIVATE)
public final class JudgementFiles {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String SUFFIX = ".judge.json";

  public static void clear(Path dir) {
    if (!Files.isDirectory(dir)) {
      return;
    }
    try (var files = Files.list(dir)) {
      for (var file :
          files.filter(path -> path.getFileName().toString().endsWith(SUFFIX)).toList()) {
        Files.delete(file);
      }
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot clear the judge files in " + dir, e);
    }
  }

  public static void write(Path dir, String judgeModel, CaseResult result) {
    var judgement = result.judgement();
    if (judgement == null) {
      return;
    }
    var record = new LinkedHashMap<String, Object>();
    record.put("case", result.evalCase().id());
    record.put("judgeModel", judgeModel);
    record.put("promptVersion", judgement.verdict().promptVersion());
    record.put("verdict", judgement.verdict().result());
    record.put("reason", judgement.verdict().reason());
    record.put("costUsd", judgement.verdict().cost());
    record.put("answer", judgement.input().answer());
    record.put("sources", judgement.input().sources());
    try {
      Files.createDirectories(dir);
      Files.writeString(
          dir.resolve(result.evalCase().id() + SUFFIX),
          JSON.writerWithDefaultPrettyPrinter().writeValueAsString(record));
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot write the judgement of " + result.evalCase().id(), e);
    }
  }
}
