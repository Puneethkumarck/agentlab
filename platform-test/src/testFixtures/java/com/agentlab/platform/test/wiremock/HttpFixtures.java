package com.agentlab.platform.test.wiremock;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;

@NoArgsConstructor(access = PRIVATE)
public final class HttpFixtures {

  public static HttpResponse<String> postMessage(HttpClient http, String body)
      throws IOException, InterruptedException {
    return postMessage(http, SharedWireMock.baseUrl(), body);
  }

  public static HttpResponse<String> postMessage(HttpClient http, String baseUrl, String body)
      throws IOException, InterruptedException {
    return postMessage(http, baseUrl, "", body);
  }

  public static HttpResponse<String> postMessage(
      HttpClient http, String baseUrl, String query, String body)
      throws IOException, InterruptedException {
    var request =
        HttpRequest.newBuilder(URI.create(baseUrl + AnthropicStubs.MESSAGES_PATH + query))
            .header("x-api-key", "test-key-not-real")
            .header("content-type", "application/json")
            .POST(BodyPublishers.ofString(body))
            .build();
    return http.send(request, BodyHandlers.ofString());
  }
}
