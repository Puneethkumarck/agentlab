package com.agentlab.platform.test.wiremock;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.awaitility.Awaitility.await;

import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.StageRequest;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.MappingBuilder;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.List;

public final class AnthropicStubs {

  public static final String MESSAGES_PATH = "/v1/messages";

  private static final String SCENARIO = "anthropic-conversation";
  private static final Duration PATIENCE = Duration.ofSeconds(15);
  private static final int FIRST_PRIORITY = 1;
  private static final int FALLBACK_PRIORITY = 10;
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final WireMockServer server;

  public AnthropicStubs(WireMockServer server) {
    this.server = server;
  }

  public void stubConversation(String... responseBodies) {
    stubConversation(Duration.ZERO, responseBodies);
  }

  public void replay(ModelRecording recording) {
    if (recording.requests().isEmpty()) {
      stubConversation(recording.bodies().toArray(String[]::new));
    } else {
      server.stubFor(post(urlPathEqualTo(MESSAGES_PATH)).willReturn(StageReplies.of(recording)));
    }
  }

  public void failOnUnrecordedRequests() {
    var unrecorded =
        server.getAllServeEvents().stream()
            .map(event -> event.getResponse().getHeaders())
            .filter(headers ->
                headers != null && headers.getHeader(StageReplies.UNRECORDED).isPresent())
            .map(headers -> headers.getHeader(StageReplies.UNRECORDED).firstValue())
            .toList()
            .reversed();
    if (!unrecorded.isEmpty()) {
      throw new AssertionError(String.join(System.lineSeparator(), unrecorded));
    }
  }

  public void stubSlowConversation(Duration delay, String... responseBodies) {
    stubConversation(delay, responseBodies);
  }

  private void stubConversation(Duration delay, String... responseBodies) {
    for (var turn = 0; turn < responseBodies.length; turn++) {
      server.stubFor(
          post(urlPathEqualTo(MESSAGES_PATH))
              .inScenario(SCENARIO)
              .whenScenarioStateIs(turn == 0 ? STARTED : "turn-" + turn)
              .willSetStateTo("turn-" + (turn + 1))
              .willReturn(
                  okJson(responseBodies[turn]).withFixedDelay(Math.toIntExact(delay.toMillis()))));
    }
  }

  public void stubConversationFor(String model, String... responseBodies) {
    var scenario = SCENARIO + "-" + model;
    for (var turn = 0; turn < responseBodies.length; turn++) {
      server.stubFor(
          forModel(model)
              .inScenario(scenario)
              .whenScenarioStateIs(turn == 0 ? STARTED : "turn-" + turn)
              .willSetStateTo("turn-" + (turn + 1))
              .willReturn(okJson(responseBodies[turn])));
    }
  }

  public void stubFailureFor(String model, int status) {
    server.stubFor(forModel(model).atPriority(FALLBACK_PRIORITY).willReturn(failure(status)));
  }

  public void delayEveryReply(Duration delay) {
    server.setGlobalFixedDelay(Math.toIntExact(delay.toMillis()));
  }

  public void stubFailureForInput(String input, int status) {
    server.stubFor(
        post(urlPathEqualTo(MESSAGES_PATH))
            .withHeader(StageRequest.INPUT_HEADER, equalTo(input))
            .atPriority(FIRST_PRIORITY)
            .willReturn(failure(status)));
  }

  public List<JsonNode> messageRequestsFor(String model) {
    return messageRequests().stream()
        .filter(request -> model.equals(request.path("model").asString()))
        .toList();
  }

  private static MappingBuilder forModel(String model) {
    return post(urlPathEqualTo(MESSAGES_PATH))
        .withRequestBody(matchingJsonPath("$.model", equalTo(model)));
  }

  private static ResponseDefinitionBuilder failure(int status) {
    return aResponse()
        .withStatus(status)
        .withHeader("Content-Type", "application/json")
        .withBody(
            "{\"type\":\"error\",\"error\":{\"type\":\"api_error\",\"message\":\"Internal server error\"}}");
  }

  public void stubFailure(int status) {
    server.stubFor(post(urlPathEqualTo(MESSAGES_PATH)).willReturn(failure(status)));
  }

  public List<JsonNode> messageRequests() {
    return server.findAll(postRequestedFor(urlPathEqualTo(MESSAGES_PATH))).stream()
        .map(request -> JSON.readTree(request.getBodyAsString()))
        .toList();
  }

  public void awaitRequests(int count) {
    await().atMost(PATIENCE).until(() -> messageRequests().size() >= count);
  }

  public List<String> messageHeaders(String name) {
    return server.findAll(postRequestedFor(urlPathEqualTo(MESSAGES_PATH))).stream()
        .map(request -> request.getHeader(name))
        .toList();
  }

  public static String toolUse(String toolUseId, String name, String inputJson) {
    var content =
        "{\"type\":\"tool_use\",\"id\":\"%s\",\"name\":\"%s\",\"input\":%s}"
            .formatted(toolUseId, name, inputJson);
    return message(content, "tool_use");
  }

  public static String endTurn(String text) {
    var content =
        "{\"type\":\"text\",\"text\":%s,\"citations\":null}"
            .formatted(JSON.writeValueAsString(text));
    return message(content, "end_turn");
  }

  public static String cutOff(String text) {
    var message = (ObjectNode) JSON.readTree(endTurn(text));
    message.put("stop_reason", "max_tokens");
    return JSON.writeValueAsString(message);
  }

  public static String refusal() {
    var message = (ObjectNode) JSON.readTree(message("", "refusal"));
    message
        .putObject("stop_details")
        .put("type", "refusal")
        .put("category", "general_harms")
        .put("explanation", "This request was declined.");
    ((ObjectNode) message.get("usage")).put("output_tokens", 0);
    return JSON.writeValueAsString(message);
  }

  public static String emptyReply() {
    var message = (ObjectNode) JSON.readTree(message("", "end_turn"));
    ((ObjectNode) message.get("usage")).put("output_tokens", 0);
    return JSON.writeValueAsString(message);
  }

  public static String withThinking(String reply, String thinking, String signature) {
    var message = (ObjectNode) JSON.readTree(reply);
    var content = (ArrayNode) message.get("content");
    content
        .insertObject(0)
        .put("type", "thinking")
        .put("thinking", thinking)
        .put("signature", signature);
    return JSON.writeValueAsString(message);
  }

  public static String withUsage(String reply, int inputTokens, int outputTokens) {
    var message = (ObjectNode) JSON.readTree(reply);
    var usage = (ObjectNode) message.get("usage");
    usage.put("input_tokens", inputTokens);
    usage.put("output_tokens", outputTokens);
    return JSON.writeValueAsString(message);
  }

  public static String withCacheUsage(String reply, int cacheReadTokens, int cacheWriteTokens) {
    var message = (ObjectNode) JSON.readTree(reply);
    var usage = (ObjectNode) message.get("usage");
    usage.put("cache_read_input_tokens", cacheReadTokens);
    usage.put("cache_creation_input_tokens", cacheWriteTokens);
    return JSON.writeValueAsString(message);
  }

  private static String message(String content, String stopReason) {
    return """
    {"id":"msg_scripted","type":"message","role":"assistant","model":"claude-opus-5-5",\
    "content":[%s],"stop_reason":"%s","stop_sequence":null,\
    "usage":{"input_tokens":100,"output_tokens":20,"cache_creation_input_tokens":0,\
    "cache_read_input_tokens":0,"server_tool_use":null,"service_tier":"standard"}}\
    """
        .formatted(content, stopReason);
  }
}
