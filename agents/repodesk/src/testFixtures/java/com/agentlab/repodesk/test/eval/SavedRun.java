package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseResult.Judgement;
import com.agentlab.platform.eval.CaseResult.ModelSwitch;
import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.Grader;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public record SavedRun(Path folder) {

  private static final String ABOUT = "run.json";
  private static final String CASE = ".case.json";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  public record About(String model, String systemPrompt, LocalDate day) {}

  private record SavedCase(
      String question,
      CaseRun run,
      @Nullable Judgement judgement,
      @Nullable ModelSwitch modelSwitch) {}

  public static SavedRun start(Path folder, About about) {
    var saved = new SavedRun(folder);
    saved.write(ABOUT, about);
    return saved;
  }

  public About about() {
    return read(ABOUT, About.class);
  }

  public void save(CaseResult result) {
    write(
        result.evalCase().id() + CASE,
        new SavedCase(
            result.evalCase().question(), result.run(), result.judgement(), result.modelSwitch()));
  }

  public EvalReport graded(EvalDataset dataset, List<Grader> graders) {
    var missing =
        dataset.cases().stream()
            .map(EvalCase::id)
            .filter(id -> !Files.exists(folder.resolve(id + CASE)))
            .toList();
    if (!missing.isEmpty()) {
      throw new IllegalArgumentException(
          "The run in %s is not complete, it lacks the cases %s".formatted(folder, missing));
    }
    var about = about();
    return new EvalReport(
        dataset.agent(),
        about.model(),
        about.systemPrompt(),
        dataset.cases().stream().map(evalCase -> graded(evalCase, graders)).toList());
  }

  private CaseResult graded(EvalCase evalCase, List<Grader> graders) {
    var saved = read(evalCase.id() + CASE, SavedCase.class);
    if (!saved.question().equals(evalCase.question())) {
      throw new IllegalArgumentException(
          "The run in %s asked case %s in other words".formatted(folder, evalCase.id()));
    }
    var run = saved.run();
    var metrics = new HashMap<String, Double>();
    graders.forEach(grader -> metrics.putAll(grader.metrics(evalCase, run)));
    return new CaseResult(
        evalCase,
        run,
        graders.stream()
            .map(grader -> grader.failure(evalCase, run))
            .flatMap(Optional::stream)
            .toList(),
        saved.judgement(),
        metrics,
        saved.modelSwitch());
  }

  private void write(String file, Object value) {
    try {
      Files.createDirectories(folder);
      Files.writeString(
          folder.resolve(file), JSON.writerWithDefaultPrettyPrinter().writeValueAsString(value));
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot save " + file + " in " + folder, failure);
    }
  }

  private <T> T read(String file, Class<T> type) {
    try {
      return JSON.readValue(Files.readString(folder.resolve(file)), type);
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot read " + file + " in " + folder, failure);
    }
  }
}
