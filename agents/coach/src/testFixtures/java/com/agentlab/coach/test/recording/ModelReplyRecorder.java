package com.agentlab.coach.test.recording;

import com.agentlab.coach.test.eval.Scenario;
import com.agentlab.coach.test.eval.ScenarioPlayer;
import com.agentlab.coach.test.eval.Spending;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.test.recording.AnthropicRecordingProxy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Slf4j
@RequiredArgsConstructor
public final class ModelReplyRecorder {

  private final String anthropicApi;
  private final RecordedScenarios scenarios;
  private final LocalDate today;

  public List<String> record(List<String> names, String... settings) {
    var wanted = scenarios.named(names);
    var spending =
        new Spending(Objects.requireNonNull(scenarios.set().costCapUsd()), BigDecimal.ZERO);
    try (var claude = AnthropicRecordingProxy.to(anthropicApi);
        var coach = RecordedCoach.start(claude.baseUrl(), settings)) {
      var player = new ScenarioPlayer(coach, spending);
      var check =
          new RecordingCheck(coach.context().getBean(AgentModelProperties.class).pinnedId());
      return wanted.stream()
          .filter(scenario -> !isRecorded(scenario, player, check, claude))
          .map(Scenario::id)
          .toList();
    }
  }

  private boolean isRecorded(
      Scenario scenario,
      ScenarioPlayer player,
      RecordingCheck check,
      AnthropicRecordingProxy claude) {
    claude.reset();
    var played = player.play(scenario, BigDecimal.ZERO);
    var replies = claude.replies();
    var problems = check.problems(scenario, played, replies);
    log.info(
        "Scenario {}: {} replies, {} USD, problems {}",
        scenario.id(),
        replies.size(),
        played.spent().toPlainString(),
        problems);
    if (problems.isEmpty()) {
      scenarios.write(scenario, replies, today);
    }
    return problems.isEmpty();
  }
}
