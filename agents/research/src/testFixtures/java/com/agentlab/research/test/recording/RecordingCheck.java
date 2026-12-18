package com.agentlab.research.test.recording;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.StreamSupport;

/**
 * The recorder's strict success check (#78): a recording holds only a clean happy path, never an
 * error, fallback, repair or reminder turn.
 */
@NoArgsConstructor(access = PRIVATE)
public final class RecordingCheck {

  public static final String FINAL_ANSWER = "final_answer";

  public static List<String> problems(
      RecordedScenario scenario, String pinnedModel, RecordedRun run) {
    var problems = new ArrayList<String>();
    if (!scenario.outcome().name().equals(run.outcome())) {
      problems.add("outcome: expected %s, got %s".formatted(scenario.outcome(), run.outcome()));
    } else if (scenario.outcome() == RecordedScenario.Outcome.ANSWERED && run.citations() == 0) {
      problems.add("outcome: answered without citations");
    }
    var replies = run.replies();
    var called = new TreeSet<String>();
    replies.stream()
        .limit(Math.max(0, replies.size() - 1))
        .forEach(reply -> called.addAll(tools(reply)));
    called.remove(FINAL_ANSWER);
    if (!called.equals(new TreeSet<>(scenario.tools()))) {
      problems.add(
          "tools: expected %s, called %s".formatted(new TreeSet<>(scenario.tools()), called));
    }
    if (!called.isEmpty() && run.stubbedToolRequests() == 0) {
      problems.add("no tool request reached the stubs: the tools are not on WireMock");
    }
    run.unmatchedToolRequests()
        .forEach(request -> problems.add("unmatched tool request: " + request));
    for (var i = 0; i < replies.size(); i++) {
      var model = replies.get(i).path("model").asString("");
      if (!pinnedModel.equals(model)) {
        problems.add(
            "reply %d came from %s, not the pinned %s".formatted(i + 1, model, pinnedModel));
      }
    }
    for (var i = 0; i < replies.size() - 1; i++) {
      var tools = tools(replies.get(i));
      if (tools.isEmpty()) {
        problems.add("reply %d calls no tool (a reminder turn)".formatted(i + 1));
      } else if (tools.contains(FINAL_ANSWER)) {
        problems.add(
            "reply %d calls final_answer before the last reply (a repair turn)".formatted(i + 1));
      }
    }
    if (!replies.isEmpty()) {
      var last = tools(replies.getLast());
      if (!last.equals(List.of(FINAL_ANSWER))) {
        problems.add("the last reply calls %s, not only final_answer".formatted(last));
      }
    }
    return List.copyOf(problems);
  }

  public static List<String> tools(JsonNode reply) {
    return StreamSupport.stream(reply.path("content").spliterator(), false)
        .filter(block -> "tool_use".equals(block.path("type").asString("")))
        .map(block -> block.path("name").asString(""))
        .toList();
  }
}
