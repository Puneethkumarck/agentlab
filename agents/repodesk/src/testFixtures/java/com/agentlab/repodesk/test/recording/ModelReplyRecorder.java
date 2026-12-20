package com.agentlab.repodesk.test.recording;

import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.recording.AnthropicRecordingProxy;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.channel.Screener;
import com.agentlab.repodesk.test.config.MovableClock;
import com.agentlab.repodesk.test.config.StartedAgent;
import com.agentlab.repodesk.test.github.StandInGitHub;
import com.agentlab.repodesk.test.slack.StandInSlack;
import com.agentlab.repodesk.test.slack.WorkThreads;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

@Slf4j
@RequiredArgsConstructor
public final class ModelReplyRecorder {

  private static final Instant NOW = Instant.parse("2026-03-05T08:00:00Z");
  private static final int PICK_UP_AT_THE_START = 1;
  private static final Duration LONGEST_RUN = Duration.ofMinutes(3);

  private final String anthropicApi;
  private final String typeSafeApi;
  private final ScenarioFiles files;
  private final LocalDate today;

  public List<String> record(List<RecordedScenario> scenarios, String... settings) {
    try (var claude = AnthropicRecordingProxy.to(anthropicApi);
        var jev = JevRecordingProxy.to(typeSafeApi);
        var slack = StandInSlack.start();
        var gitHub = StandInGitHub.start();
        var agent =
            StartedAgent.start(
                SharedPostgres.newDatabase(),
                slack,
                gitHub,
                new MovableClock(NOW),
                new WorkThreads(LONGEST_RUN),
                Stream.concat(
                        Stream.of(
                            "--AGENTLAB_OTLP_ENABLED=false",
                            "--spring.ai.model.chat=anthropic",
                            "--spring.ai.anthropic.base-url=" + claude.baseUrl(),
                            "--application.clients.typesafe.url=" + jev.baseUrl()),
                        Stream.of(settings))
                    .toArray(String[]::new))) {
      requireScreener(agent, scenarios);
      agent.work().awaitDone(PICK_UP_AT_THE_START);
      return scenarios.stream()
          .filter(scenario -> {
            slack.reset();
            agent.work().reset();
            claude.reset();
            jev.reset();
            return !isRecorded(scenario, agent, slack, claude, jev);
          })
          .map(RecordedScenario::id)
          .toList();
    }
  }

  private boolean isRecorded(
      RecordedScenario scenario,
      StartedAgent agent,
      StandInSlack slack,
      AnthropicRecordingProxy claude,
      JevRecordingProxy jev) {
    try {
      scenario.sendTo(slack);
      agent.work().awaitDone(slack.eventsSent());
      var run = new RecordedRun(slack.actions(), claude.replies(), jev.decisions());
      var problems = check(agent).problems(scenario, run);
      if (problems.isEmpty()) {
        files.write(scenario, run, today);
        log.info("Recorded {} in {} replies", scenario.id(), run.replies().size());
        return true;
      }
      log.warn("Not recorded {}: {}", scenario.id(), String.join(" | ", problems));
    } catch (RuntimeException failure) {
      log.warn("Not recorded {}: {}", scenario.id(), failure.toString(), failure);
    } catch (AssertionError stillRunning) {
      log.warn("Not recorded {}, and none after it: {}", scenario.id(), stillRunning.getMessage());
      throw stillRunning;
    }
    return false;
  }

  private static RecordingCheck check(StartedAgent agent) {
    return new RecordingCheck(
        agent.context().getBean(AgentModelProperties.class).pinnedId(),
        agent.context().getBean(RepodeskProperties.class).screening().model());
  }

  private static void requireScreener(StartedAgent agent, List<RecordedScenario> scenarios) {
    if (scenarios.stream().anyMatch(RecordedScenario::isScreened)
        && agent.context().getBeanProvider(Screener.class).getIfAvailable() == null) {
      throw new IllegalStateException(
          "Nothing recorded: set TYPESAFE_API_KEY to record a screened scenario");
    }
  }
}
