package com.agentlab.research.test.stubs.chat;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

import com.github.tomakehurst.wiremock.WireMockServer;

public final class ChatEndpointStubs {

  private final WireMockServer server;
  private final String path;
  private final String errorBody;

  public ChatEndpointStubs(WireMockServer server, String path, String errorBody) {
    this.server = server;
    this.path = path;
    this.errorBody = errorBody;
  }

  public void stubFailure(int status) {
    server.stubFor(
        post(urlPathEqualTo(path))
            .willReturn(
                aResponse()
                    .withStatus(status)
                    .withHeader("Content-Type", "application/json")
                    .withBody(errorBody)));
  }

  public int requestsFor(String model) {
    return server
        .findAll(
            postRequestedFor(urlPathEqualTo(path))
                .withRequestBody(matchingJsonPath("$.model", equalTo(model))))
        .size();
  }
}
