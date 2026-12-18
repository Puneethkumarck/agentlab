package com.agentlab.research.test.recording;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.research.test.stubs.frankfurter.FrankfurterStubs;
import com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs;
import com.agentlab.research.test.stubs.wikipedia.WikipediaStubs;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.StreamSupport;

@NoArgsConstructor(access = PRIVATE)
public final class RecordingCheck {

  public static final String FINAL_ANSWER = "final_answer";

  private static final Map<String, String> STUB_PATHS =
      Map.of(
          "exchange_rate", FrankfurterStubs.BASE_PATH,
          "weather", OpenMeteoStubs.GEOCODING_PATH,
          "wiki_search", WikipediaStubs.BASE_PATH,
          "wiki_page", WikipediaStubs.BASE_PATH);

  public static List<String> problems(
      RecordedScenario scenario, String pinnedModel, RecordedRun run) {
    var problems = new ArrayList<String>();
    if (!scenario.outcome().name().equals(run.outcome())) {
      problems.add("outcome: expected %s, got %s".formatted(scenario.outcome(), run.outcome()));
    } else if (scenario.outcome() == RecordedScenario.Outcome.ANSWERED && run.citations() == 0) {
      problems.add("outcome: answered without citations");
    }
    var replies = run.replies();
    var calls =
        replies.stream()
            .limit(Math.max(0, replies.size() - 1))
            .flatMap(reply -> tools(reply).stream())
            .filter(tool -> !FINAL_ANSWER.equals(tool))
            .toList();
    if (scenario.callsInOrder() && !calls.equals(scenario.calls())) {
      problems.add("tool calls: expected %s in order, made %s".formatted(scenario.calls(), calls));
    } else if (!scenario.callsInOrder()
        && !new TreeSet<>(calls).equals(new TreeSet<>(scenario.calls()))) {
      problems.add(
          "tools: expected %s, called %s"
              .formatted(new TreeSet<>(scenario.calls()), new TreeSet<>(calls)));
    }
    new TreeSet<>(calls)
        .stream()
            .filter(tool -> STUB_PATHS.containsKey(tool))
            .filter(tool ->
                run.stubbedToolRequests().stream()
                    .noneMatch(url -> url.startsWith(STUB_PATHS.get(tool))))
            .forEach(tool ->
                problems.add(
                    "%s never reached its stub under %s: the tool is not on WireMock"
                        .formatted(tool, STUB_PATHS.get(tool))));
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
        problems.add("reply %d calls no tool (a reminder step)".formatted(i + 1));
      } else if (tools.contains(FINAL_ANSWER)) {
        problems.add(
            "reply %d calls final_answer before the last reply (a repair step)".formatted(i + 1));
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
