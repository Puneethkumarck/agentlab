package com.agentlab.platform.eval.test.support;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;

import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@NoArgsConstructor(access = PRIVATE)
public final class TranscriptFiles {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static void write(
      Path dir, EvalCase evalCase, CaseRun run, List<Map<String, Object>> exchanges) {
    var transcript = new LinkedHashMap<String, Object>();
    transcript.put("case", evalCase.id());
    transcript.put("question", evalCase.question());
    transcript.put("outcome", run.outcome());
    transcript.put("answer", run.answer());
    transcript.put("usage", run.usage());
    transcript.put("costUsd", run.cost());
    transcript.put("calls", exchanges);
    try {
      Files.createDirectories(dir);
      Files.writeString(
          dir.resolve(evalCase.id() + ".json"),
          JSON.writerWithDefaultPrettyPrinter().writeValueAsString(transcript));
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot write the transcript of " + evalCase.id(), e);
    }
  }

  public static int calls(Path dir, EvalCase evalCase) {
    try {
      return JSON.readTree(Files.readString(dir.resolve(evalCase.id() + ".json")))
          .get("calls")
          .size();
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read the transcript of " + evalCase.id(), e);
    }
  }
}
