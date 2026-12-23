package com.agentlab.repodesk.test.fixtures;

import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.uses;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.slack.test.SlackAction;
import com.agentlab.repodesk.test.recording.RecordedRun;
import com.agentlab.repodesk.test.recording.RecordedScenario;
import com.agentlab.repodesk.test.recording.ScenarioFiles;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@NoArgsConstructor(access = PRIVATE)
public final class RecordingTestFixtures {

  public static final String OPUS = "claude-opus-5-5";
  public static final String JEV = "jev-1.16.0";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static RecordedRun answered(RecordedScenario scenario, String reply) {
    return new RecordedRun(List.of(replied(scenario, reply)), List.of(finalAnswer()), List.of());
  }

  public static SlackAction replied(RecordedScenario scenario, String text) {
    return SlackAction.replied(CHANNEL, scenario.thread(), text);
  }

  public static List<String> scriptedReplies(RecordedScenario scenario) {
    return switch (scenario) {
      case CODE_QUESTION, SCREENED_QUESTION ->
          List.of(
              readsFile("src/main/java/com/acme/shop/CheckoutLimits.java"),
              answers("At most 40 items.", "`MAX_ITEMS` sets it.", 1));
      case STATUS_QUESTION ->
          List.of(
              uses(
                  "github_actions_list",
                  Map.of("method", "list_workflow_runs", "resource_id", "check.yml")),
              answers("Yes, its last check failed.", "I cannot see why.", 1));
      case FOLLOW_UP ->
          List.of(
              readsFile("docs/adr/0001-refunds-by-hand.md"),
              answers("A wrong refund costs more than the wait.", "The record says so.", 1));
      case NOT_FOUND -> List.of(findsNothing("a warranty"));
      case SCREENED_CHAT -> List.of();
    };
  }

  public static ScenarioFiles scriptedFiles() throws IOException {
    var files = new ScenarioFiles(Files.createTempDirectory("scripted-recordings"));
    for (var scenario : RecordedScenario.values()) {
      var replies = scriptedReplies(scenario).stream().map(JSON::readTree).toList();
      var decisions =
          scenario.isScreened() ? List.of(decision(scenario.decision())) : List.<JsonNode>of();
      files.write(
          scenario, new RecordedRun(List.of(), replies, decisions), LocalDate.parse("2026-12-20"));
    }
    return files;
  }

  public static JsonNode finalAnswer() {
    return JSON.readTree(answers("At most 40.", "`MAX_ITEMS` sets it.", 1));
  }

  public static JsonNode decision(String option) {
    return JSON.readTree(
        """
        {"model":"jev-1.16.0","answers":{"action":{"type":"choice","choice":"%s","confidence":0.9,
           "probabilities":{"answer":0.25,"offer":0.25,"ignore":0.5}}},
         "usage":{"input_tokens":500,"output_tokens":38}}
        """
            .formatted(option));
  }
}
