package com.agentlab.research.evals;

import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.eval.EvalRunner;
import com.agentlab.platform.eval.JudgeVerdict;
import com.agentlab.platform.eval.PassRateGate;
import com.agentlab.platform.eval.ResultsTable;
import com.agentlab.platform.eval.test.support.CommandLineOverrides;
import com.agentlab.platform.eval.test.support.EvalRecorderConfiguration;
import com.agentlab.platform.eval.test.support.FailedCasesFile;
import com.agentlab.platform.eval.test.support.JudgeFactory;
import com.agentlab.platform.eval.test.support.JudgementFiles;
import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.research.ResearchApplication;
import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.test.eval.EvalWikipedia;
import com.agentlab.research.test.eval.ResearchEvalTarget;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cache.CacheManager;

@Slf4j
public final class ResearchEval {

  private static final String JUDGE_PROMPT = "groundedness-judge";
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
      var caches = context.getBean(CacheManager.class);
      var target =
          new ResearchEvalTarget(
              context.getBean(ResearchEngine.class), recorder, wikipedia, transcripts);
      var model = context.getBean(AgentModelProperties.class);
      var judge =
          JudgeFactory.groundedness(JUDGE_PROMPT, dataset.judge(), model, recorder.delegate());
      if (judge.isEmpty()) {
        log.info(
            "Groundedness judge skipped: the dataset names none, or the provider {} is not"
                + " Anthropic",
            model.provider());
      }
      JudgementFiles.clear(transcripts);
      FailedCasesFile.clear(transcripts);
      var judgeModel = dataset.judge() == null ? "" : dataset.judge().model();
      var report =
          new EvalRunner(judge.orElse(null))
              .run(
                  dataset,
                  target,
                  model.pinnedId(),
                  loop,
                  result -> {
                    JudgementFiles.write(transcripts, judgeModel, result);
                    caches.getCacheNames().forEach(name -> caches.getCache(name).clear());
                  });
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
      FailedCasesFile.write(transcripts, report);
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
    return CommandLineOverrides.merged(
        List.of(
            "--server.port=0",
            "--management.otlp.metrics.export.enabled=false",
            "--application.clients.wikipedia.url=" + wikipedia.baseUrl()),
        args);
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
