package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.eval.EvalRunner;
import com.agentlab.platform.eval.FallbackRerun;
import com.agentlab.platform.eval.Grader;
import com.agentlab.platform.eval.test.support.CircuitPrimaryModel;
import com.agentlab.platform.eval.test.support.EvalRecorderConfiguration;
import com.agentlab.platform.eval.test.support.JudgeFactory;
import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.repodesk.RepodeskApplication;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.channel.MentionHandler;
import com.agentlab.repodesk.test.eval.AnswerBars.Bar;
import com.agentlab.repodesk.test.github.RepositoryCopy;
import com.agentlab.repodesk.test.github.StandInGitHub;
import com.agentlab.repodesk.test.slack.StandInSlack;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.support.GenericApplicationContext;

@Slf4j
public final class AnswerEval {

  private static final String JUDGE_PROMPT = "groundedness-judge";
  private static final Duration LONGEST_WAIT = Duration.ofMinutes(2);

  private final Path results;
  private final EvalDataset dataset;
  private final AnswerKey key;
  private final List<Grader> graders;

  public AnswerEval(Path evals, String repository) {
    this.results = evals.resolve("results.md");
    this.dataset = EvalDatasets.load(evals.resolve("questions.yaml"));
    this.key = AnswerKey.load(evals.resolve("answer-key.yaml"));
    this.graders = ReplyGraders.of(key, repository);
    var problems = key.problemsWith(dataset);
    if (!problems.isEmpty()) {
      throw new IllegalArgumentException(
          "The eval did not start, its key has problems:\n" + String.join("\n", problems));
    }
  }

  public SavedRun ask(RepositoryCopy copy, Instant takenAt, Path folder, String... settings) {
    try (var slack = StandInSlack.start();
        var gitHub = StandInGitHub.serving(copy);
        var context = agent(slack, gitHub, takenAt, settings)) {
      var model = context.getBean(AgentModelProperties.class);
      var recorder = (RecordingChatModel) context.getBean(ChatModel.class);
      var prompt = context.getBean(RepodeskProperties.class).prompt().systemVersion();
      var saved =
          SavedRun.start(
              folder, new SavedRun.About(model.pinnedId(), prompt, LocalDate.now(ZoneOffset.UTC)));
      var judge =
          JudgeFactory.groundedness(JUDGE_PROMPT, dataset.judge(), model, recorder.delegate());
      var breaker = context.getBean("modelCircuitBreaker", CircuitBreaker.class);
      new EvalRunner(
              graders,
              judge.map(ReplyJudge::new).orElse(null),
              new FallbackRerun(model.fallbackId(), new CircuitPrimaryModel(breaker), LONGEST_WAIT))
          .run(
              dataset,
              new AnswerEvalTarget(
                  context.getBean(MentionHandler.class), recorder, slack, key, folder),
              model.pinnedId(),
              prompt,
              result -> {
                saved.save(result);
                log(result);
              });
      return saved;
    }
  }

  public List<Bar> grade(SavedRun saved) {
    var report = saved.graded(dataset, graders);
    AnswerResultsTable.write(results, report, key, saved.about().day());
    report.results().stream()
        .filter(result -> !result.passed())
        .forEach(
            result -> log.info("Case {} failed: {}", result.evalCase().id(), result.failures()));
    var bars = AnswerBars.of(report, key, dataset.threshold());
    bars.forEach(bar -> log.info("{}", bar));
    return bars;
  }

  private static ConfigurableApplicationContext agent(
      StandInSlack slack, StandInGitHub gitHub, Instant takenAt, String... settings) {
    var standIns =
        Stream.of(
            "--server.port=0",
            "--management.otlp.metrics.export.enabled=false",
            "--spring.ai.model.chat=anthropic",
            "--repodesk.repository=" + gitHub.repository(),
            "--application.clients.github.url=" + gitHub.url(),
            "--application.clients.github.token=" + StandInGitHub.TOKEN,
            "--application.clients.typesafe.api-key=",
            "--application.slack.api-url=" + slack.apiUrl(),
            "--application.slack.app-token=" + StandInSlack.APP_TOKEN,
            "--application.slack.bot-token=" + StandInSlack.BOT_TOKEN);
    return new SpringApplicationBuilder(RepodeskApplication.class, EvalRecorderConfiguration.class)
        .initializers(context ->
            ((GenericApplicationContext) context)
                .registerBean(
                    "clockOfTheCopy",
                    Clock.class,
                    () -> Clock.fixed(takenAt, ZoneOffset.UTC),
                    definition -> definition.setPrimary(true)))
        .run(Stream.concat(standIns, Stream.of(settings)).toArray(String[]::new));
  }

  private static void log(CaseResult result) {
    log.info(
        "Case {} {}: {} {}, {} USD with the judge, {} ms, groundedness {}",
        result.evalCase().id(),
        result.passed() ? "passed" : "failed",
        result.run().outcome(),
        result.failures(),
        result.spent().toPlainString(),
        result.run().latency().toMillis(),
        result.judgement() == null ? "not judged" : result.judgement().verdict());
  }
}
