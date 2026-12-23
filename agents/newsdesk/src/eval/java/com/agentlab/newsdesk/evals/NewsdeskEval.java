package com.agentlab.newsdesk.evals;

import com.agentlab.newsdesk.NewsdeskApplication;
import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.label.LabelSheetRepository;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.test.eval.DigestEval;
import com.agentlab.newsdesk.test.eval.DigestResultsTable;
import com.agentlab.newsdesk.test.eval.EvalPlan;
import com.agentlab.newsdesk.test.eval.LabelledDays;
import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.eval.PassRateGate;
import com.agentlab.platform.eval.test.support.EvalRecorderConfiguration;
import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.test.postgres.SharedPostgres;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.builder.SpringApplicationBuilder;

@Slf4j
public final class NewsdeskEval {

  private NewsdeskEval() {}

  public static void main(String[] args) {
    var plan = EvalPlan.of(List.of(args), System.getenv("NEWSDESK_CORPUS_DIR"));
    var dataset = EvalDatasets.load(plan.dataset());
    var missed = new ArrayList<String>();
    try (var postgres = SharedPostgres.forThisProgram();
        var context =
            new SpringApplicationBuilder(NewsdeskApplication.class, EvalRecorderConfiguration.class)
                .run(
                    postgres.arguments(
                        "--server.port=0",
                        NewsChannelProperties.WITHOUT_SLACK,
                        "--management.otlp.metrics.export.enabled=false",
                        "--spring.ai.model.chat=anthropic",
                        "--newsdesk.corpus.directory=" + plan.corpus()))) {
      var days =
          new LabelledDays(
                  context.getBean(NewsDayProvider.class),
                  context.getBean(LabelSheetRepository.class))
              .of(dataset);
      var eval =
          new DigestEval(
              context.getBean(DigestEngine.class),
              (RecordingChatModel) context.getBean(ChatModel.class),
              context.getBean("modelCircuitBreaker", CircuitBreaker.class),
              context.getBean(AgentModelProperties.class));
      for (var variant : plan.variants()) {
        var report = eval.run(dataset, days, variant, plan.transcripts());
        report.results().forEach(NewsdeskEval::log);
        DigestResultsTable.write(plan.results(), report, LocalDate.now(ZoneOffset.UTC));
        var verdict = PassRateGate.check(dataset, report);
        log.info("{}: {}; results in {}", variant.id(), verdict.message(), plan.results());
        if (!verdict.passed()) {
          missed.add(verdict.message());
        }
      }
    }
    if (!missed.isEmpty()) {
      throw EvalGateFailedException.of(missed);
    }
  }

  private static void log(CaseResult result) {
    log.info(
        "{} {}: {} {}, {} USD with the judge, groundedness {}",
        result.evalCase().question(),
        result.passed() ? "passed" : "failed",
        result.metrics(),
        result.failures(),
        result.spent().toPlainString(),
        result.judgement() == null ? "not judged" : result.judgement().verdict());
  }

  static final class EvalGateFailedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private EvalGateFailedException(String message) {
      super(message);
    }

    static EvalGateFailedException of(List<String> missed) {
      return new EvalGateFailedException(String.join(" | ", missed));
    }
  }
}
