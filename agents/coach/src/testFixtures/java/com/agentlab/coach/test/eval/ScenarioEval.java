package com.agentlab.coach.test.eval;

import com.agentlab.coach.CoachApplication;
import com.agentlab.coach.application.config.EpisodeProperties;
import com.agentlab.coach.application.config.MarkingProperties;
import com.agentlab.coach.application.config.TurnProperties;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.infrastructure.course.CourseFiles;
import com.agentlab.coach.infrastructure.engine.CoachTools;
import com.agentlab.coach.test.config.MovableClockConfiguration;
import com.agentlab.coach.test.config.StartedCoach;
import com.agentlab.coach.test.eval.GradedAnswers.GradedAnswer;
import com.agentlab.platform.eval.test.support.EvalRecorderConfiguration;
import com.agentlab.platform.eval.test.support.SavedRun;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.test.postgres.SharedPostgres;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

@Slf4j
public final class ScenarioEval {

  public static final String ANSWERS = "answers";

  private final Path results;
  private final Path course;
  private final ScenarioSet scenarios;
  private final GradedAnswers answers;

  public ScenarioEval(Path evals, Path course) {
    this.results = evals.resolve("results.md");
    this.course = course;
    this.scenarios = ScenarioSet.load(evals.resolve("scenarios.yaml"));
    this.answers = GradedAnswers.load(evals.resolve("graded-answers.yaml"));
  }

  public Optional<CoachReport> run(EvalArguments arguments, String... settings) {
    requireGoodFiles(CourseFiles.read(course));
    var files = new PlayedFiles(arguments.folder());
    var open = open(files).only(arguments.only());
    if (!open.isEmpty()) {
      if (!arguments.hasKey()) {
        throw new IllegalArgumentException(
            "Set ANTHROPIC_API_KEY to play %s of the run in %s"
                .formatted(open.names(), arguments.folder()));
      }
      play(files, open, settings);
    }
    return arguments.only().isEmpty() ? Optional.of(grade(files)) : Optional.empty();
  }

  private CoachReport grade(PlayedFiles files) {
    var open = open(files);
    if (!open.isEmpty()) {
      throw new IllegalStateException(
          "%s did not end; go on with the run in %s".formatted(open.names(), files.folder()));
    }
    var about = new SavedRun(files.folder()).about();
    var report =
        new CoachReport(
            about.model(),
            about.day(),
            Objects.requireNonNull(scenarios.passShare()),
            scenarios.scenarios().stream()
                .map(
                    scenario -> ScenarioResult.of(scenario, files.scenario(scenario).orElseThrow()))
                .toList(),
            answers.answers().stream()
                .map(answer -> GradedAnswerResult.of(answer, files.answer(answer).orElseThrow()))
                .toList());
    ResultsFile.write(results, report);
    return report;
  }

  private void play(PlayedFiles files, Open open, String... settings) {
    var spending = new Spending(Objects.requireNonNull(scenarios.costCapUsd()), spent(files));
    spending.requireRoom();
    try (var coach = start(null, settings)) {
      requireSameSettings(files, about(coach.context()));
      var player = new ScenarioPlayer(coach, spending);
      play(files, open.withLimit(null), player, spending);
      for (var answer : open.answers()) {
        spending.requireRoom();
        var before = files.answer(answer).map(PlayedAnswer::spent).orElse(BigDecimal.ZERO);
        files.save(answer, player.mark(answer, before));
      }
    }
    for (var limit : open.limits()) {
      try (var coach = start(limit, settings)) {
        play(files, open.withLimit(limit), new ScenarioPlayer(coach, spending), spending);
      }
    }
    spending.requireRoom();
  }

  private static void play(
      PlayedFiles files, List<Scenario> wanted, ScenarioPlayer player, Spending spending) {
    for (var scenario : wanted) {
      spending.requireRoom();
      var before = files.scenario(scenario).map(PlayedScenario::spent).orElse(BigDecimal.ZERO);
      var played = player.play(scenario, before);
      files.save(scenario, played);
      log.info(
          "Scenario {}: {}, {} USD",
          scenario.id(),
          played.hasEnded() ? ScenarioResult.of(scenario, played).failures() : played.error(),
          played.spent().toPlainString());
    }
  }

  private void requireGoodFiles(Course course) {
    var problems =
        Stream.concat(
                scenarios.problemsWith(course).stream(), answers.problemsWith(course).stream())
            .toList();
    if (!problems.isEmpty()) {
      throw new IllegalArgumentException(
          "The eval did not start, its files have problems:\n" + String.join("\n", problems));
    }
  }

  private static void requireSameSettings(PlayedFiles files, SavedRun.About now) {
    var saved = new SavedRun(files.folder());
    if (!saved.isStarted()) {
      SavedRun.start(files.folder(), now);
      return;
    }
    var differences = saved.differences(now);
    if (!differences.isEmpty()) {
      throw new IllegalArgumentException(
          "The run in %s cannot go on: %s"
              .formatted(files.folder(), String.join("; ", differences)));
    }
  }

  private static SavedRun.About about(ConfigurableApplicationContext context) {
    var model = context.getBean(AgentModelProperties.class);
    var turn = context.getBean(TurnProperties.class);
    return new SavedRun.About(
        model.pinnedId(),
        turn.prompt().toString(),
        Map.of(
            "turn", turn.run().toString(),
            "compaction", turn.compaction().toString(),
            "marking", context.getBean(MarkingProperties.class).toString(),
            "episode", context.getBean(EpisodeProperties.class).toString(),
            "tools", tools(context),
            "effort", model.effort(),
            "course", Integer.toHexString(context.getBean(Course.class).hashCode())),
        LocalDate.now(ZoneOffset.UTC));
  }

  private static String tools(ConfigurableApplicationContext context) {
    var definitions =
        Stream.of(context.getBean(CoachTools.class).getToolCallbacks())
            .map(tool -> tool.getToolDefinition().toString())
            .toList();
    return Integer.toHexString(definitions.hashCode());
  }

  private StartedCoach start(@Nullable Integer compactAboveTokens, String... settings) {
    var own =
        Stream.of(
            "--server.port=0",
            "--management.otlp.metrics.export.enabled=false",
            "--spring.ai.model.chat=anthropic",
            "--coach.course.file=" + course);
    var limit =
        compactAboveTokens == null
            ? Stream.<String>of()
            : Stream.of("--coach.turn.compaction.above-tokens=" + compactAboveTokens);
    return new StartedCoach(
        new SpringApplicationBuilder(
                CoachApplication.class,
                EvalRecorderConfiguration.class,
                MovableClockConfiguration.class)
            .run(
                Stream.of(own, SharedPostgres.newDatabase().arguments(), Stream.of(settings), limit)
                    .flatMap(Function.identity())
                    .toArray(String[]::new)));
  }

  private BigDecimal spent(PlayedFiles files) {
    return Stream.concat(
            scenarios.scenarios().stream()
                .flatMap(scenario -> files.scenario(scenario).stream())
                .map(PlayedScenario::spent),
            answers.answers().stream()
                .flatMap(answer -> files.answer(answer).stream())
                .map(PlayedAnswer::spent))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  private Open open(PlayedFiles files) {
    return new Open(
        scenarios.scenarios().stream()
            .filter(scenario -> files.scenario(scenario).filter(PlayedScenario::hasEnded).isEmpty())
            .toList(),
        answers.answers().stream()
            .filter(answer -> files.answer(answer).filter(PlayedAnswer::hasEnded).isEmpty())
            .toList(),
        Stream.concat(scenarios.scenarios().stream().map(Scenario::id), Stream.of(ANSWERS))
            .toList());
  }

  private record Open(List<Scenario> scenarios, List<GradedAnswer> answers, List<String> known) {

    Open only(List<String> names) {
      var unknown = names.stream().filter(name -> !known.contains(name)).toList();
      if (!unknown.isEmpty()) {
        throw new IllegalArgumentException("There is no scenario " + unknown);
      }
      return names.isEmpty()
          ? this
          : new Open(
              scenarios.stream().filter(scenario -> names.contains(scenario.id())).toList(),
              names.contains(ANSWERS) ? answers : List.of(),
              known);
    }

    boolean isEmpty() {
      return scenarios.isEmpty() && answers.isEmpty();
    }

    List<String> names() {
      return Stream.concat(
              scenarios.stream().map(Scenario::id),
              answers.isEmpty() ? Stream.of() : Stream.of(ANSWERS))
          .toList();
    }

    List<Integer> limits() {
      return scenarios.stream()
          .map(Scenario::compactAboveTokens)
          .filter(Objects::nonNull)
          .distinct()
          .toList();
    }

    List<Scenario> withLimit(@Nullable Integer limit) {
      return scenarios.stream()
          .filter(scenario -> Objects.equals(scenario.compactAboveTokens(), limit))
          .toList();
    }
  }
}
