package com.agentlab.newsdesk.evals;

import com.agentlab.newsdesk.NewsdeskApplication;
import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.newsdesk.test.eval.WholeRuns;
import com.agentlab.newsdesk.test.recording.RecordedRun;
import com.agentlab.newsdesk.test.recording.RecordedScenario;
import com.agentlab.newsdesk.test.recording.ScenarioRecorder;
import com.agentlab.newsdesk.test.recording.SchemaReport;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.recording.AnthropicRecordingProxy;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.builder.SpringApplicationBuilder;

@Slf4j
public final class RecordModelReplies {

  private static final Path RECORDINGS = Path.of("src/businessTest/resources/recordings");
  private static final String ANTHROPIC_API = "https://api.anthropic.com";

  private RecordModelReplies() {}

  public static void main(String[] args) {
    var scenarios = RecordedScenario.named(List.of(args));
    var failures = new ArrayList<String>();
    try (var postgres = SharedPostgres.forThisProgram();
        var proxy = AnthropicRecordingProxy.to(ANTHROPIC_API);
        var context =
            new SpringApplicationBuilder(NewsdeskApplication.class)
                .run(
                    postgres.arguments(
                        "--server.port=0",
                        NewsChannelProperties.WITHOUT_SLACK,
                        "--management.otlp.metrics.export.enabled=false",
                        "--spring.ai.model.chat=anthropic",
                        "--newsdesk.corpus.directory=fixture-days",
                        "--spring.ai.anthropic.base-url=" + proxy.baseUrl(),
                        "--spring.ai.anthropic.max-retries=0"))) {
      var newsDays = context.getBean(NewsDayProvider.class);
      var engine = context.getBean(DigestEngine.class);
      var model = context.getBean(AgentModelProperties.class);
      for (var scenario : scenarios) {
        proxy.reset();
        try {
          var problems = recordOne(newsDays, engine, proxy, model, scenario);
          if (!problems.isEmpty()) {
            log.warn("Not recorded {}: {}", scenario.id(), String.join(" | ", problems));
            failures.add(scenario.id());
          }
        } catch (RuntimeException e) {
          log.warn("Not recorded {}: {}", scenario.id(), e.toString(), e);
          failures.add(scenario.id());
        }
      }
    }
    if (!failures.isEmpty()) {
      throw new IllegalStateException(
          "Scenarios not recorded, earlier recordings kept: " + String.join(", ", failures));
    }
  }

  private static List<String> recordOne(
      NewsDayProvider newsDays,
      DigestEngine engine,
      AnthropicRecordingProxy proxy,
      AgentModelProperties model,
      RecordedScenario scenario) {
    if (!(newsDays.newsDay(scenario.date()) instanceof NewsDayState.Complete complete)) {
      throw new IllegalStateException("Not a complete fixture day: " + scenario.date());
    }
    var run = WholeRuns.digest(engine, complete.day(), scenario.variant());
    var recorded = new RecordedRun(run, proxy.requests(), proxy.replies());
    recorded
        .replies()
        .forEach(reply ->
            log.info(
                "Schema report {}: {}", scenario.id(), SchemaReport.of(reply, model.maxTokens())));
    var problems =
        new ScenarioRecorder(RECORDINGS, model.pinnedId())
            .record(scenario, recorded, LocalDate.now(ZoneOffset.UTC));
    if (problems.isEmpty()) {
      log.info("Recorded {}", scenario.id());
    }
    return problems;
  }
}
