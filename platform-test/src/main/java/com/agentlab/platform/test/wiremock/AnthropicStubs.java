package com.agentlab.platform.test.wiremock;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;

import com.github.tomakehurst.wiremock.WireMockServer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

public final class AnthropicStubs {

  public static final String MESSAGES_PATH = "/v1/messages";

  private static final String SCENARIO = "anthropic-conversation";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final WireMockServer server;

  public AnthropicStubs(WireMockServer server) {
    this.server = server;
  }

  public void stubConversation(String... responseBodies) {
    for (var turn = 0; turn < responseBodies.length; turn++) {
      server.stubFor(
          post(urlPathEqualTo(MESSAGES_PATH))
              .inScenario(SCENARIO)
              .whenScenarioStateIs(turn == 0 ? STARTED : "turn-" + turn)
              .willSetStateTo("turn-" + (turn + 1))
              .willReturn(okJson(responseBodies[turn])));
    }
  }

  public void stubFailure(int status) {
    server.stubFor(
        post(urlPathEqualTo(MESSAGES_PATH))
            .willReturn(
                aResponse()
                    .withStatus(status)
                    .withHeader("Content-Type", "application/json")
                    .withBody(
                        "{\"type\":\"error\",\"error\":{\"type\":\"api_error\",\"message\":\"Internal server error\"}}")));
  }

  public List<JsonNode> messageRequests() {
    return server.findAll(postRequestedFor(urlPathEqualTo(MESSAGES_PATH))).stream()
        .map(request -> JSON.readTree(request.getBodyAsString()))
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
