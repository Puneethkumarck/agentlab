package com.agentlab.research.evals;

import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.eval.EvalRunner;
import com.agentlab.platform.eval.JudgeVerdict;
import com.agentlab.platform.eval.PassRateGate;
import com.agentlab.platform.eval.ResultsTable;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.research.ResearchApplication;
import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.test.eval.EvalRecorderConfiguration;
import com.agentlab.research.test.eval.EvalWikipedia;
import com.agentlab.research.test.eval.JudgeFactory;
import com.agentlab.research.test.eval.JudgementFiles;
import com.agentlab.research.test.eval.RecordingChatModel;
import com.agentlab.research.test.eval.ResearchEvalTarget;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Stream;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.builder.SpringApplicationBuilder;

@Slf4j
public final class ResearchEval {

  private static final Path DATASET = Path.of("evals/seed.yaml");
  private static final Path RESULTS = Path.of("evals/results.md");
  private static final Path TRANSCRIPTS = Path.of("build/eval-transcripts");

  private ResearchEval() {}

  public static void main(String[] args) {
    var dataset = EvalDatasets.load(DATASET);
    try (var wikipedia = EvalWikipedia.proxyingLiveWikipedia();
        var context =
            new SpringApplicationBuilder(ResearchApplication.class, EvalRecorderConfiguration.class)
                .run(withOverrides(wikipedia, args))) {
      var properties = context.getBean(ResearchProperties.class);
      var loop = properties.loop().name().toLowerCase(Locale.ROOT).replace('_', '-');
      var transcripts = TRANSCRIPTS.resolve(loop);
      var recorder = (RecordingChatModel) context.getBean(ChatModel.class);
      var target =
          new ResearchEvalTarget(
              context.getBean(ResearchEngine.class), recorder, wikipedia, transcripts);
      var model = context.getBean(AgentModelProperties.class);
      var judge = JudgeFactory.groundedness(dataset.judge(), model, recorder.delegate());
      if (judge.isEmpty()) {
        log.info(
            "Groundedness judge skipped: the dataset names none, or the provider {} is not"
                + " Anthropic",
            model.provider());
      }
      JudgementFiles.clear(transcripts);
      var judgeModel = dataset.judge() == null ? "" : dataset.judge().model();
      var report =
          new EvalRunner(judge.orElse(null))
              .run(
                  dataset,
                  target,
                  model.pinnedId(),
                  loop,
                  result -> JudgementFiles.write(transcripts, judgeModel, result));
      report.results().stream()
          .filter(result -> !result.passed())
          .forEach(result ->
              log.warn(
                  "Case {} failed: {}",
                  result.evalCase().id(),
                  String.join(" | ", result.failures())));
      report.results().stream()
          .filter(result -> result.judgement() != null)
          .filter(result -> result.judgement().verdict().result() != JudgeVerdict.Result.PASS)
          .forEach(result ->
              log.warn(
                  "Case {} groundedness {}: {}",
                  result.evalCase().id(),
                  result.judgement().verdict().result(),
                  result.judgement().verdict().reason()));
      ResultsTable.write(RESULTS, report, LocalDate.now(ZoneOffset.UTC));
      var verdict = PassRateGate.check(dataset, report);
      log.info(
          "{}; mean cost {} USD per task, p95 latency {} ms; results in {}, transcripts in {}",
          verdict.message(),
          report.meanCost(),
          report.p95Latency().toMillis(),
          RESULTS,
          transcripts);
      if (!verdict.passed()) {
        throw EvalGateFailedException.of(verdict.message());
      }
    }
  }

  private static String[] withOverrides(EvalWikipedia wikipedia, String[] args) {
    return Stream.concat(
            Stream.of(
                "--server.port=0",
                "--management.otlp.metrics.export.enabled=false",
                "--application.clients.wikipedia.url=" + wikipedia.baseUrl()),
            Arrays.stream(args))
        .toArray(String[]::new);
  }

  static final class EvalGateFailedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private EvalGateFailedException(String message) {
      super(message);
    }

    static EvalGateFailedException of(String message) {
      return new EvalGateFailedException(message);
    }
  }
}
