package com.agentlab.coach.test.fixtures;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static java.util.stream.Collectors.joining;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.api.model.ReplyResponse;
import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.coach.api.model.SessionResponse.StoredTurnResponse;
import com.agentlab.coach.api.model.TurnResponse;
import com.agentlab.platform.run.RunOutcome;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class ReplyFixtures {

  public static final String ASK_WIND = "How do I see that the wind is right?";
  public static final String WIND_REPLY = "Watch the leaves: they move all the time.";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static String read(String id, String concept) {
    return toolUse(id, "read_concept", "{\"concept\":\"" + concept + "\"}");
  }

  public static String showProgress(String id) {
    return toolUse(id, "show_progress", "{}");
  }

  public static String reply(String id, String text, String... concepts) {
    var used = Stream.of(concepts).map("\"%s\""::formatted).collect(joining(",", "[", "]"));
    return toolUse(id, "final_answer", "{\"reply\":\"" + text + "\",\"concepts\":" + used + "}");
  }

  static String finalAnswer(String id, String arguments) {
    return toolUse(id, "final_answer", arguments);
  }

  public static String notFound(String id, String missing) {
    return toolUse(id, "final_answer", "{\"notFound\":\"" + missing + "\"}");
  }

  public static String inOneReply(String first, String second) {
    var reply = (ObjectNode) JSON.readTree(first);
    ((ArrayNode) reply.get("content")).add(JSON.readTree(second).get("content").get(0));
    return JSON.writeValueAsString(reply);
  }

  public static TurnResponse answered(UUID runId, String text, String... concepts) {
    return TurnResponse.builder()
        .outcome(RunOutcome.ANSWERED)
        .runId(runId)
        .reply(new ReplyResponse(text, List.of(concepts), null))
        .remembered(List.of())
        .refused(List.of())
        .build();
  }

  public static TurnResponse ended(UUID runId, RunOutcome outcome, String code) {
    return TurnResponse.builder()
        .outcome(outcome)
        .errorCode(code)
        .runId(runId)
        .remembered(List.of())
        .refused(List.of())
        .build();
  }

  public static StoredTurnResponse stored(
      StoredTurnResponse read, int number, String message, TurnResponse turn) {
    return StoredTurnResponse.builder()
        .number(number)
        .runId(turn.runId())
        .at(read.at())
        .message(message)
        .reply(turn.reply())
        .build();
  }

  public static List<String> messagesOf(SessionResponse session) {
    return session.turns().stream().map(StoredTurnResponse::message).toList();
  }

  public static String summary(String text) {
    return endTurn(JSON.writeValueAsString(Map.of("summary", text)));
  }

  public static String[] replies(int count) {
    return IntStream.rangeClosed(1, count)
        .mapToObj(number -> reply("toolu_" + number, "Reply " + number + "."))
        .toArray(String[]::new);
  }

  public static String textOf(JsonNode request) {
    var content = request.at("/messages/0/content");
    return content.isString() ? content.asString() : content.at("/0/text").asString();
  }
}
