package com.agentlab.research.evals;

import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.test.recording.AnthropicRecordingProxy;
import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.ModelRecordings;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.ResearchApplication;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.domain.research.ResearchRun;
import com.agentlab.research.test.config.FixedClockConfiguration;
import com.agentlab.research.test.recording.RecordedRun;
import com.agentlab.research.test.recording.RecordedScenario;
import com.agentlab.research.test.recording.RecordingCheck;
import com.agentlab.research.test.stubs.frankfurter.FrankfurterStubs;
import com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs;
import com.agentlab.research.test.stubs.wikipedia.WikipediaStubs;

import com.github.tomakehurst.wiremock.WireMockServer;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cache.CacheManager;

@Slf4j
public final class RecordModelReplies {

  private static final Path RECORDINGS = Path.of("src/businessTest/resources/recordings");
  private static final String ANTHROPIC_API = "https://api.anthropic.com";

  private RecordModelReplies() {}

  public static void main(String[] args) {
    var tools = SharedWireMock.server();
    try {
      record(tools, args);
    } finally {
      tools.stop();
    }
  }

  private static void record(WireMockServer tools, String[] args) {
    var scenarios = selected(args);
    var failures = new ArrayList<String>();
    try (var proxy = AnthropicRecordingProxy.to(ANTHROPIC_API);
        var context =
            new SpringApplicationBuilder(ResearchApplication.class, FixedClockConfiguration.class)
                .run(
                    "--server.port=0",
                    "--management.otlp.metrics.export.enabled=false",
                    "--research.loop=framework",
                    "--spring.ai.anthropic.base-url=" + proxy.baseUrl(),
                    "--spring.ai.anthropic.max-retries=0",
                    "--application.clients.frankfurter.url="
                        + tools.baseUrl()
                        + FrankfurterStubs.BASE_PATH,
                    "--application.clients.wikipedia.url="
                        + tools.baseUrl()
                        + WikipediaStubs.BASE_PATH,
                    "--application.clients.open-meteo.geocoding-url="
                        + tools.baseUrl()
                        + OpenMeteoStubs.GEOCODING_PATH,
                    "--application.clients.open-meteo.forecast-url="
                        + tools.baseUrl()
                        + OpenMeteoStubs.FORECAST_PATH,
                    "--application.clients.open-meteo.archive-url="
                        + tools.baseUrl()
                        + OpenMeteoStubs.ARCHIVE_PATH)) {
      var engine = context.getBean(ResearchEngine.class);
      var caches = context.getBean(CacheManager.class);
      var pinned = context.getBean(AgentModelProperties.class).pinnedId();
      for (var scenario : scenarios) {
        tools.resetAll();
        proxy.reset();
        caches.getCacheNames().forEach(name -> caches.getCache(name).clear());
        scenario.stub(tools);
        try {
          var problems = recordOne(engine, proxy, tools, pinned, scenario);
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
      ResearchEngine engine,
      AnthropicRecordingProxy proxy,
      WireMockServer tools,
      String pinned,
      RecordedScenario scenario) {
    var run = run(engine, scenario);
    var recorded =
        new RecordedRun(
            run.outcome().name(),
            run instanceof ResearchRun.Answered answered ? answered.report().citations().size() : 0,
            proxy.replies(),
            tools.getAllServeEvents().stream().map(event -> event.getRequest().getUrl()).toList(),
            tools.findAllUnmatchedRequests().stream()
                .map(request -> request.getMethod() + " " + request.getUrl())
                .toList());
    var problems = RecordingCheck.problems(scenario, pinned, recorded);
    if (problems.isEmpty()) {
      var file =
          ModelRecordings.write(
              RECORDINGS,
              ModelRecording.of(
                  scenario.id(),
                  scenario.question(),
                  LocalDate.now(ZoneOffset.UTC),
                  recorded.replies()));
      log.info("Recorded {} in {} replies: {}", scenario.id(), recorded.replies().size(), file);
    }
    return problems;
  }

  private static ResearchRun run(ResearchEngine engine, RecordedScenario scenario) {
    return engine.research(new Question(scenario.question()));
  }

  private static List<RecordedScenario> selected(String[] args) {
    if (args.length == 0) {
      return List.of(RecordedScenario.values());
    }
    var known = Arrays.stream(RecordedScenario.values()).map(RecordedScenario::id).toList();
    var unknown = Arrays.stream(args).filter(id -> !known.contains(id)).toList();
    if (!unknown.isEmpty()) {
      throw new IllegalArgumentException(
          "Unknown scenarios %s; the scenarios are %s".formatted(unknown, known));
    }
    var ids = Arrays.asList(args);
    return Arrays.stream(RecordedScenario.values()).filter(s -> ids.contains(s.id())).toList();
  }
}
