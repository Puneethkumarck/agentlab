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

/**
 * A WireMock proxy between an agent and the Messages API that keeps the response bodies the API
 * sent, so a recording holds real bytes (AG-X6). Headers are never kept: the API key, organization
 * and request IDs travel in them.
 */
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
    var server = new WireMockServer(options().dynamicPort());
    server.start();
    server.stubFor(
        post(urlPathEqualTo(MESSAGES_PATH)).willReturn(aResponse().proxiedFrom(apiBaseUrl)));
    return new AnthropicRecordingProxy(server);
  }

  public String baseUrl() {
    return server.baseUrl();
  }

  public List<JsonNode> replies() {
    var events =
        server.getAllServeEvents().stream()
            .filter(event -> MESSAGES_PATH.equals(event.getRequest().getUrl()))
            .filter(event -> event.getResponse().getStatus() == OK)
            .sorted(Comparator.comparing(event -> event.getRequest().getLoggedDate()))
            .toList();
    var replies = new ArrayList<JsonNode>();
    for (var event : events) {
      var reply = (ObjectNode) JSON.readTree(body(event));
      reply.put("id", RECORDED_ID + (replies.size() + 1));
      replies.add(reply);
    }
    return List.copyOf(replies);
  }

  public void reset() {
    server.resetRequests();
  }

  @Override
  public void close() {
    server.stop();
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
