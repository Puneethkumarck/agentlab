package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.eval.EvalRunner;
import com.agentlab.platform.eval.Grader;
import com.agentlab.platform.eval.test.support.SavedRun;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.channel.Screener;
import com.agentlab.repodesk.test.eval.AnswerBars.Bar;
import com.agentlab.repodesk.test.github.RepositoryCopy;
import com.agentlab.repodesk.test.github.StandInGitHub;
import com.agentlab.repodesk.test.slack.StandInSlack;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
public final class ScreeningEval {

  private static final List<Grader> GRADERS =
      List.of((evalCase, run) ->
          evalCase.outcome().equals(run.outcome())
              ? Optional.empty()
              : Optional.of("decided %s, not %s".formatted(run.outcome(), evalCase.outcome())));

  private final Path results;
  private final EvalDataset dataset;
  private final EarlierMessages threads;

  public ScreeningEval(Path evals) {
    this.results = evals.resolve("screening-results.md");
    this.dataset = EvalDatasets.load(evals.resolve("screening.yaml"));
    this.threads = EarlierMessages.load(evals.resolve("screening-threads.yaml"));
  }

  public SavedRun ask(
      RepositoryCopy copy, Instant now, Path folder, String typeSafeKey, String... settings) {
    var all =
        Stream.concat(
                Stream.of(
                    "--application.clients.typesafe.api-key=" + typeSafeKey,
                    "--spring.ai.anthropic.api-key=not-used"),
                Stream.of(settings))
            .toArray(String[]::new);
    try (var slack = StandInSlack.start();
        var gitHub = StandInGitHub.serving(copy);
        var context =
            EvalAgent.start(slack, gitHub, now, DecisionRecorderConfiguration.class, all)) {
      var properties = context.getBean(RepodeskProperties.class);
      var model = properties.screening().model();
      var prompt = properties.prompt().screeningVersion();
      var saved =
          SavedRun.start(folder, new SavedRun.About(model, prompt, LocalDate.now(ZoneOffset.UTC)));
      new EvalRunner(GRADERS, null, null)
          .run(
              dataset,
              new ScreeningEvalTarget(
                  context.getBean(Screener.class),
                  context.getBean(RecordingDecisionModel.class),
                  threads,
                  properties.screening()),
              model,
              prompt,
              saved::save);
      return saved;
    }
  }

  public List<Bar> grade(SavedRun saved) {
    var report = saved.graded(dataset, GRADERS);
    ScreeningResultsTable.write(results, report, saved.about().day());
    report.results().stream().filter(result -> !result.passed()).forEach(ScreeningEval::log);
    var bars = ScreeningBars.of(report, dataset.threshold());
    bars.forEach(bar -> log.info("{}", bar));
    return bars;
  }

  private static void log(CaseResult result) {
    log.info("Case {}: {}", result.evalCase().id(), result.failures());
  }
}
