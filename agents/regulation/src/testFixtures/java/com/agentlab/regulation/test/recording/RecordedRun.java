package com.agentlab.regulation.test.recording;

import com.agentlab.regulation.api.model.AnswerResponse;
import com.agentlab.regulation.api.model.CitationResponse;
import com.agentlab.regulation.api.model.ClaimResponse;
import com.agentlab.regulation.api.model.QuestionResponse;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public record RecordedRun(QuestionResponse response, List<JsonNode> replies) {

  private static final String FINAL_ANSWER = "final_answer";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  public RecordedRun {
    replies = List.copyOf(replies);
  }

  public List<String> claims() {
    return claimsGiven().map(ClaimResponse::text).toList();
  }

  public List<String> claimsOfTheModel() {
    return answers(replies.getLast())
        .flatMap(answer -> answer.path("claims").valueStream())
        .map(claim -> claim.path("text").asString())
        .toList();
  }

  List<String> citations() {
    return claimsGiven()
        .flatMap(claim -> claim.citations().stream())
        .map(CitationResponse::address)
        .distinct()
        .toList();
  }

  List<String> lookups() {
    return tools().filter(tool -> !FINAL_ANSWER.equals(tool)).toList();
  }

  long finalAnswers() {
    return tools().filter(FINAL_ANSWER::equals).count();
  }

  List<String> stopReasons() {
    return replies.stream().map(reply -> reply.path("stop_reason").asString("")).toList();
  }

  private Stream<ClaimResponse> claimsGiven() {
    return Optional.ofNullable(response.answer()).map(AnswerResponse::claims).stream()
        .flatMap(List::stream);
  }

  private Stream<String> tools() {
    return replies.stream()
        .flatMap(RecordedRun::blocks)
        .filter(block -> "tool_use".equals(block.path("type").asString("")))
        .map(block -> block.path("name").asString());
  }

  private static Stream<JsonNode> blocks(JsonNode reply) {
    return reply.path("content").valueStream();
  }

  private static Stream<JsonNode> answers(JsonNode reply) {
    var handedIn =
        blocks(reply)
            .filter(block -> FINAL_ANSWER.equals(block.path("name").asString("")))
            .map(block -> block.path("input"))
            .toList();
    return handedIn.isEmpty() ? writtenAnswers(reply) : handedIn.stream();
  }

  private static Stream<JsonNode> writtenAnswers(JsonNode reply) {
    return blocks(reply)
        .filter(block -> "text".equals(block.path("type").asString("")))
        .map(block -> JSON.readTree(block.path("text").asString()));
  }
}
