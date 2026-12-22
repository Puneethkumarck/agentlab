package com.agentlab.coach.test.recording;

import com.agentlab.coach.test.eval.PlayedScenario;
import com.agentlab.coach.test.eval.PlayedStep;
import com.agentlab.coach.test.eval.Scenario;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.eval.ScenarioResult;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public record RecordingCheck(String model) {

  private static final Pattern ACCOUNT =
      Pattern.compile(
          "sk-ant-|x-api-key|anthropic-organization-id|request[-_]id|\\breq_|bearer ",
          Pattern.CASE_INSENSITIVE);

  public List<String> problems(Scenario scenario, PlayedScenario played, List<JsonNode> replies) {
    if (!played.hasEnded()) {
      return List.of("it broke off: " + played.error());
    }
    return Stream.of(
            ScenarioResult.of(scenario, played).failures().stream(),
            episodes(scenario, played),
            finalAnswers(scenario, replies),
            repliesWithoutATool(played, replies),
            otherModels(replies),
            replies.stream().map(JsonNode::toString).flatMap(RecordingCheck::accountIn))
        .flatMap(Function.identity())
        .toList();
  }

  public static Stream<String> accountIn(String text) {
    return ACCOUNT
        .matcher(text)
        .results()
        .map(found -> "it holds \"%s\", which may identify the account".formatted(found.group()));
  }

  private static Stream<String> episodes(Scenario scenario, PlayedScenario played) {
    var expected =
        scenario.sessions().stream()
            .filter(session -> session.steps().stream().anyMatch(RecordingCheck::isMessage))
            .count();
    var written = played.steps().stream().filter(step -> step.episode() != null).count();
    return written == expected
        ? Stream.empty()
        : Stream.of("episodes: expected %d, got %d".formatted(expected, written));
  }

  private static Stream<String> finalAnswers(Scenario scenario, List<JsonNode> replies) {
    var expected =
        scenario.sessions().stream()
            .flatMap(session -> session.steps().stream())
            .filter(RecordingCheck::isMessage)
            .count();
    var given =
        replies.stream()
            .flatMap(reply -> reply.path("content").valueStream())
            .filter(block -> "final_answer".equals(block.path("name").asString("")))
            .count();
    return given == expected
        ? Stream.empty()
        : Stream.of("final answers: expected %d, got %d".formatted(expected, given));
  }

  private static Stream<String> repliesWithoutATool(PlayedScenario played, List<JsonNode> replies) {
    var expected = played.steps().stream().mapToInt(PlayedStep::repliesWithoutATool).sum();
    var given = replies.stream().filter(reply -> !callsATool(reply)).count();
    return given == expected
        ? Stream.empty()
        : Stream.of(
            "replies without a tool call: expected %d, got %d, so one was a reminder or a repair"
                .formatted(expected, given));
  }

  private static boolean callsATool(JsonNode reply) {
    return reply
        .path("content")
        .valueStream()
        .anyMatch(block -> "tool_use".equals(block.path("type").asString("")));
  }

  private Stream<String> otherModels(List<JsonNode> replies) {
    return replies.stream()
        .map(reply -> reply.path("model").asString(""))
        .filter(used -> !model.equals(used))
        .map(used -> "a reply came from \"%s\", not the pinned %s".formatted(used, model));
  }

  private static boolean isMessage(Step step) {
    return step.message() != null;
  }
}
