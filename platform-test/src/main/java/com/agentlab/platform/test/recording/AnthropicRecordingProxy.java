package com.agentlab.platform.test.recording;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.zip.GZIPInputStream;

public final class AnthropicRecordingProxy implements AutoCloseable {

  public static final String RECORDED_ID = "msg_recorded_";
  public static final String MESSAGES_PATH = "/v1/messages";

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final int OK = 200;

  private final WireMockServer server;

  private AnthropicRecordingProxy(WireMockServer server) {
    this.server = server;
  }

  public static AnthropicRecordingProxy to(String apiBaseUrl) {
    var server =
        new WireMockServer(
            options().dynamicPort().bindAddress("127.0.0.1").preserveUserAgentProxyHeader(true));
    server.start();
    server.stubFor(
        post(urlPathEqualTo(MESSAGES_PATH)).willReturn(aResponse().proxiedFrom(apiBaseUrl)));
    return new AnthropicRecordingProxy(server);
  }

  public String baseUrl() {
    return "http://127.0.0.1:" + server.port();
  }

  public List<JsonNode> replies() {
    var replies = new ArrayList<JsonNode>();
    for (var event : answered()) {
      var reply = (ObjectNode) JSON.readTree(body(event));
      reply.put("id", RECORDED_ID + (replies.size() + 1));
      replies.add(reply);
    }
    return List.copyOf(replies);
  }

  public List<StageRequest> requests() {
    var requests =
        answered().stream()
            .map(ServeEvent::getRequest)
            .filter(request ->
                request.containsHeader(StageRequest.STAGE_HEADER)
                    && request.containsHeader(StageRequest.INPUT_HEADER))
            .map(request ->
                new StageRequest(
                    request.getHeader(StageRequest.STAGE_HEADER),
                    request.getHeader(StageRequest.INPUT_HEADER)))
            .toList();
    if (!requests.isEmpty() && requests.size() != answered().size()) {
      throw new IllegalStateException(
          "Only %d of %d recorded requests name their stage and input"
              .formatted(requests.size(), answered().size()));
    }
    return requests;
  }

  public void reset() {
    server.resetRequests();
  }

  @Override
  public void close() {
    server.stop();
  }

  private List<ServeEvent> answered() {
    return server.getAllServeEvents().stream()
        .filter(event -> MESSAGES_PATH.equals(event.getRequest().getUrl().split("\\?", 2)[0]))
        .filter(event -> event.getResponse().getStatus() == OK)
        .sorted(Comparator.comparing(event -> event.getRequest().getLoggedDate()))
        .toList();
  }

  private static String body(ServeEvent event) {
    var bytes = event.getResponse().getBody();
    if (bytes.length > 1 && bytes[0] == (byte) 0x1f && bytes[1] == (byte) 0x8b) {
      try (var in = new GZIPInputStream(new ByteArrayInputStream(bytes))) {
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
      } catch (IOException e) {
        throw new UncheckedIOException("Cannot unzip a recorded reply", e);
      }
    }
    return new String(bytes, StandardCharsets.UTF_8);
  }
}
