package com.agentlab.research.test.eval;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

import com.github.tomakehurst.wiremock.WireMockServer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EvalWikipediaTest {

  private static final String USER_AGENT = "AgentLabResearchBot/0.1 (https://example.org)";

  private final WireMockServer upstream =
      new WireMockServer(options().dynamicPort().bindAddress("127.0.0.1"));
  private final HttpClient http = HttpClient.newHttpClient();
  private EvalWikipedia wikipedia;

  @BeforeEach
  void start() {
    upstream.start();
    upstream.stubFor(get(urlPathEqualTo("/w/api.php")).willReturn(okJson("{}")));
    wikipedia = EvalWikipedia.proxying(upstream.baseUrl());
  }

  @AfterEach
  void stop() {
    wikipedia.close();
    upstream.stop();
  }

  @Test
  void shouldForwardResearchsUserAgentToWikipedia() throws Exception {
    // given
    var request =
        HttpRequest.newBuilder(URI.create(wikipedia.baseUrl() + "/w/api.php?action=query"))
            .header("User-Agent", USER_AGENT)
            .build();

    // when
    http.send(request, HttpResponse.BodyHandlers.discarding());

    // then
    upstream.verify(
        getRequestedFor(urlPathEqualTo("/w/api.php"))
            .withHeader("User-Agent", equalTo(USER_AGENT)));
  }
}
