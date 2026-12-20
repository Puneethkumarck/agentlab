package com.agentlab.repodesk.test.recording;

import com.agentlab.repodesk.test.slack.SlackAction;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.stream.Stream;

public record RecordingCheck(String answerModel, String screeningModel) {

  public List<String> problems(RecordedScenario scenario, RecordedRun run) {
    return Stream.of(
            screening(scenario, run.decisions()),
            posted(scenario, run.actions()),
            finalAnswers(scenario, run.replies()),
            otherModels(answerModel, run.replies()),
            otherModels(screeningModel, run.decisions()))
        .flatMap(problems -> problems)
        .toList();
  }

  private static Stream<String> screening(RecordedScenario scenario, List<JsonNode> decisions) {
    var expected = scenario.isScreened() ? List.of(scenario.decision()) : List.<String>of();
    var decided =
        decisions.stream()
            .flatMap(decision -> decision.path("answers").valueStream())
            .map(answer -> answer.path("choice").asString(""))
            .toList();
    return decided.equals(expected)
        ? Stream.empty()
        : Stream.of("screening: expected %s, got %s".formatted(expected, decided));
  }

  private static Stream<String> posted(RecordedScenario scenario, List<SlackAction> actions) {
    var shown =
        actions.stream().filter(action -> action.kind() != SlackAction.Kind.ACKNOWLEDGED).toList();
    if (!scenario.isAnswered()) {
      return shown.isEmpty()
          ? Stream.empty()
          : Stream.of("expected nothing in Slack, got %s".formatted(shown));
    }
    var replies =
        shown.stream()
            .filter(action -> action.kind() == SlackAction.Kind.REPLIED)
            .map(SlackAction::value)
            .toList();
    return replies.size() == 1
        ? scenario.expected().stream()
            .filter(words -> !replies.getFirst().contains(words))
            .map(words -> "no \"%s\" in the reply: %s".formatted(words, replies.getFirst()))
        : Stream.of("expected 1 reply in Slack, got %s".formatted(replies));
  }

  private static Stream<String> finalAnswers(RecordedScenario scenario, List<JsonNode> replies) {
    var expected = scenario.isAnswered() ? 1 : 0;
    var given =
        replies.stream()
            .flatMap(reply -> reply.path("content").valueStream())
            .filter(block -> "final_answer".equals(block.path("name").asString("")))
            .count();
    return given == expected
        ? Stream.empty()
        : Stream.of("expected %d final answers, so no repair, got %d".formatted(expected, given));
  }

  private static Stream<String> otherModels(String pinned, List<JsonNode> replies) {
    return replies.stream()
        .map(reply -> reply.path("model").asString(""))
        .filter(model -> !pinned.equals(model))
        .map(model -> "a reply came from \"%s\", not the pinned %s".formatted(model, pinned));
  }
}
