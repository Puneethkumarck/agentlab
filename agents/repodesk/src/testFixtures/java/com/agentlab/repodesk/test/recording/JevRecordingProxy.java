package com.agentlab.repodesk.test.recording;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

import com.agentlab.repodesk.test.typesafe.JevStubs;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.common.Gzip;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;

public final class JevRecordingProxy implements AutoCloseable {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final int OK = 200;

  private final WireMockServer server =
      new WireMockServer(
          options().dynamicPort().bindAddress("127.0.0.1").preserveUserAgentProxyHeader(true));

  public static JevRecordingProxy to(String typeSafe) {
    var proxy = new JevRecordingProxy();
    proxy.server.start();
    proxy.server.stubFor(
        post(urlPathEqualTo(JevStubs.PATH)).willReturn(aResponse().proxiedFrom(typeSafe)));
    return proxy;
  }

  public String baseUrl() {
    return "http://127.0.0.1:" + server.port();
  }

  public List<JsonNode> decisions() {
    return server.getAllServeEvents().stream()
        .filter(event -> event.getResponse().getStatus() == OK)
        .sorted(Comparator.comparing(event -> event.getRequest().getLoggedDate()))
        .map(event -> withoutIds(event.getResponse().getBody()))
        .toList();
  }

  public void reset() {
    server.resetRequests();
  }

  @Override
  public void close() {
    server.stop();
  }

  private static JsonNode withoutIds(byte[] body) {
    var text =
        Gzip.isGzipped(body) ? Gzip.unGzipToString(body) : new String(body, StandardCharsets.UTF_8);
    var decision = (ObjectNode) JSON.readTree(text);
    decision.remove(List.of("id", "request_id"));
    return decision;
  }
}
