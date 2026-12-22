package com.agentlab.coach.test.recording;

import com.agentlab.coach.test.eval.ScenarioPlayer;
import com.agentlab.coach.test.eval.Spending;
import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@RequiredArgsConstructor
public final class RecordingReplay {

  private static final BigDecimal NO_CAP = BigDecimal.valueOf(Long.MAX_VALUE);

  private final RecordedScenarios scenarios;
  private final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());

  public Map<String, List<String>> problems(String... settings) {
    var problems = new LinkedHashMap<String, List<String>>();
    try (var coach = RecordedCoach.start(SharedWireMock.baseUrl(), settings)) {
      var player = new ScenarioPlayer(coach, new Spending(NO_CAP, BigDecimal.ZERO));
      var check = RecordedCoach.check(coach);
      for (var recording : scenarios.recordings()) {
        problems.put(recording.scenario(), problems(recording, player, check));
      }
    }
    return problems;
  }

  private List<String> problems(
      ModelRecording recording, ScenarioPlayer player, RecordingCheck check) {
    var scenario = scenarios.named(List.of(recording.scenario())).getFirst();
    SharedWireMock.server().resetAll();
    anthropic.replay(recording);
    var played = player.play(scenario, BigDecimal.ZERO);
    var asked = anthropic.messageRequests().size();
    var recorded = recording.replies().size();
    return Stream.concat(
            check.problems(scenario, played, recording.replies()).stream(),
            asked == recorded
                ? Stream.<String>empty()
                : Stream.of("model requests: recorded %d, now %d".formatted(recorded, asked)))
        .toList();
  }
}
