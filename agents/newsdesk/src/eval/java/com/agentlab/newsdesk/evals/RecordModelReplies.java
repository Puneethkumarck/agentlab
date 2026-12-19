package com.agentlab.newsdesk.evals;

import com.agentlab.newsdesk.NewsdeskApplication;
import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.newsdesk.test.recording.RecordedRun;
import com.agentlab.newsdesk.test.recording.RecordedScenario;
import com.agentlab.newsdesk.test.recording.RecordingCheck;
import com.agentlab.newsdesk.test.recording.SchemaReport;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.test.recording.AnthropicRecordingProxy;
import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.ModelRecordings;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.boot.builder.SpringApplicationBuilder;

@Slf4j
public final class RecordModelReplies {

  private static final Path RECORDINGS = Path.of("src/businessTest/resources/recordings");
  private static final String ANTHROPIC_API = "https://api.anthropic.com";

  private RecordModelReplies() {}

  public static void main(String[] args) {
    var scenarios = selected(args);
    var failures = new ArrayList<String>();
    try (var proxy = AnthropicRecordingProxy.to(ANTHROPIC_API);
        var context =
            new SpringApplicationBuilder(NewsdeskApplication.class)
                .run(
                    "--server.port=0",
                    "--management.otlp.metrics.export.enabled=false",
                    "--spring.ai.model.chat=anthropic",
                    "--newsdesk.corpus.directory=fixture-days",
                    "--spring.ai.anthropic.base-url=" + proxy.baseUrl(),
                    "--spring.ai.anthropic.max-retries=0")) {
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
    var run = engine.digest(complete.day(), Variant.BASELINE);
    var recorded = new RecordedRun(run, proxy.replies());
    recorded
        .replies()
        .forEach(reply ->
            log.info(
                "Schema report {}: {}", scenario.id(), SchemaReport.of(reply, model.maxTokens())));
    var problems = RecordingCheck.problems(scenario, model.pinnedId(), recorded);
    if (problems.isEmpty()) {
      var file =
          ModelRecordings.write(
              RECORDINGS,
              ModelRecording.of(
                  scenario.id(),
                  scenario.question(),
                  LocalDate.now(ZoneOffset.UTC),
                  recorded.replies()));
      log.info("Recorded {}: {}", scenario.id(), file);
    }
    return problems;
  }

  private static List<RecordedScenario> selected(String[] args) {
    if (args.length == 0) {
      return List.of(RecordedScenario.values());
    }
    var known = Arrays.stream(RecordedScenario.values()).map(RecordedScenario::id).toList();
    var ids = Arrays.asList(args);
    if (!known.containsAll(ids)) {
      throw new IllegalArgumentException(
          "Unknown scenario in %s; the scenarios are %s".formatted(ids, known));
    }
    return Arrays.stream(RecordedScenario.values()).filter(s -> ids.contains(s.id())).toList();
  }
}
