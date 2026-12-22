package com.agentlab.platform.eval.test.support;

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
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

public record SavedRun(Path folder) {

  private static final String ABOUT = "run.json";
  private static final String CASE = ".case.json";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  public record About(String model, String variant, Map<String, String> settings, LocalDate day) {

    public About {
      settings = Map.copyOf(settings);
    }

    public About(String model, String variant, LocalDate day) {
      this(model, variant, Map.of(), day);
    }
  }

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

  public boolean isStarted() {
    return Files.exists(folder.resolve(ABOUT));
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

  public List<EvalCase> missing(EvalDataset dataset) {
    return dataset.cases().stream().filter(evalCase -> !holds(evalCase)).toList();
  }

  public BigDecimal spent(EvalDataset dataset) {
    return dataset.cases().stream()
        .filter(this::holds)
        .map(evalCase -> graded(evalCase, List.of()).spent())
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  public List<String> differences(About now) {
    var before = about();
    var settings = new TreeSet<>(before.settings().keySet());
    settings.addAll(now.settings().keySet());
    return Stream.of(
            difference("model", before.model(), now.model()),
            difference("variant", before.variant(), now.variant()),
            settings.stream()
                .flatMap(name ->
                    difference(name, before.settings().get(name), now.settings().get(name))))
        .flatMap(difference -> difference)
        .toList();
  }

  public EvalReport graded(EvalDataset dataset, List<Grader> graders) {
    var missing = missing(dataset).stream().map(EvalCase::id).toList();
    if (!missing.isEmpty()) {
      throw new IllegalArgumentException(
          "The run in %s is not complete, it lacks the cases %s".formatted(folder, missing));
    }
    var about = about();
    return new EvalReport(
        dataset.agent(),
        about.model(),
        about.variant(),
        dataset.cases().stream().map(evalCase -> graded(evalCase, graders)).toList());
  }

  private boolean holds(EvalCase evalCase) {
    return Files.exists(folder.resolve(evalCase.id() + CASE));
  }

  private static Stream<String> difference(
      String name, @Nullable String before, @Nullable String now) {
    return Objects.equals(before, now)
        ? Stream.empty()
        : Stream.of("%s was %s, is %s".formatted(name, before, now));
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
