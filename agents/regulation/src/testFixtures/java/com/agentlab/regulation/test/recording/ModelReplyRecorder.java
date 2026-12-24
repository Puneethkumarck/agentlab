package com.agentlab.regulation.test.recording;

import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.recording.AnthropicRecordingProxy;
import com.agentlab.regulation.RegulationApplication;
import com.agentlab.regulation.api.model.AskQuestionRequest;
import com.agentlab.regulation.api.model.QuestionResponse;
import com.agentlab.regulation.test.config.TestProperties;
import com.agentlab.regulation.test.recording.RecordedScenario.Setting;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@RequiredArgsConstructor
public final class ModelReplyRecorder {

  private final String anthropicApi;
  private final ScenarioFiles files;
  private final LocalDate today;

  public List<String> record(List<RecordedScenario> scenarios, String... settings) {
    try (var claude = AnthropicRecordingProxy.to(anthropicApi)) {
      return Arrays.stream(Setting.values())
          .flatMap(setting ->
              missed(
                  scenarios.stream().filter(scenario -> scenario.setting() == setting).toList(),
                  setting,
                  claude,
                  settings)
                  .stream())
          .toList();
    }
  }

  private List<String> missed(
      List<RecordedScenario> scenarios,
      Setting setting,
      AnthropicRecordingProxy claude,
      String... settings) {
    if (scenarios.isEmpty()) {
      return List.of();
    }
    try (var agent = start(setting, claude, settings)) {
      return scenarios.stream()
          .filter(scenario -> !isRecorded(scenario, agent, claude))
          .map(RecordedScenario::id)
          .toList();
    }
  }

  private boolean isRecorded(
      RecordedScenario scenario,
      ConfigurableApplicationContext agent,
      AnthropicRecordingProxy claude) {
    claude.reset();
    try {
      var run = new RecordedRun(ask(scenario, agent), claude.replies());
      var problems =
          new RecordingCheck(agent.getBean(AgentModelProperties.class).pinnedId())
              .problems(scenario, run);
      if (problems.isEmpty()) {
        files.write(scenario, run.replies(), today);
        log.info("Recorded {} in {} replies", scenario.id(), run.replies().size());
        return true;
      }
      log.warn("Not recorded {}: {}", scenario.id(), String.join(" | ", problems));
    } catch (RestClientException failure) {
      log.warn("Not recorded {}: {}", scenario.id(), failure.toString(), failure);
    }
    return false;
  }

  private static QuestionResponse ask(
      RecordedScenario scenario, ConfigurableApplicationContext agent) {
    return RestClient.create(
            "http://localhost:" + agent.getEnvironment().getRequiredProperty("local.server.port"))
        .post()
        .uri("/v1/questions")
        .contentType(MediaType.APPLICATION_JSON)
        .body(new AskQuestionRequest(scenario.question(), List.of(), null))
        .retrieve()
        .body(QuestionResponse.class);
  }

  private static ConfigurableApplicationContext start(
      Setting setting, AnthropicRecordingProxy claude, String... settings) {
    var own =
        Stream.of(
            "--server.port=0",
            "--management.otlp.metrics.export.enabled=false",
            "--spring.ai.model.chat=anthropic",
            "--spring.ai.anthropic.base-url=" + claude.baseUrl(),
            "--regulation.variant=" + setting.variant(),
            "--" + TestProperties.COMMITTED_ACTS_ONLY,
            "--regulation.corpus.directory=" + setting.acts());
    return new SpringApplicationBuilder(RegulationApplication.class)
        .run(
            Stream.of(own, SharedPostgres.newDatabase().arguments(), Stream.of(settings))
                .flatMap(arguments -> arguments)
                .toArray(String[]::new));
  }
}
