package com.agentlab.platform.test.wiremock;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.recording.StageRequest;

import lombok.NoArgsConstructor;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.List;
import java.util.stream.IntStream;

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
    return http.send(message(baseUrl, query, body).build(), BodyHandlers.ofString());
  }

  public static HttpResponse<String> postStageMessage(
      HttpClient http, String baseUrl, StageRequest stage, String body)
      throws IOException, InterruptedException {
    return http.send(stageMessage(baseUrl, stage, body), BodyHandlers.ofString());
  }

  public static List<String> postAtOnce(HttpClient http, int times, StageRequest stage) {
    var request = stageMessage(SharedWireMock.baseUrl(), stage, "{}");
    var calls =
        IntStream.range(0, times)
            .mapToObj(call -> http.sendAsync(request, BodyHandlers.ofString()))
            .toList();
    return calls.stream().map(call -> call.join().body()).toList();
  }

  private static HttpRequest stageMessage(String baseUrl, StageRequest stage, String body) {
    return message(baseUrl, "", body)
        .header(StageRequest.STAGE_HEADER, stage.stage())
        .header(StageRequest.INPUT_HEADER, stage.input())
        .build();
  }

  private static HttpRequest.Builder message(String baseUrl, String query, String body) {
    return HttpRequest.newBuilder(URI.create(baseUrl + AnthropicStubs.MESSAGES_PATH + query))
        .header("x-api-key", "test-key-not-real")
        .header("content-type", "application/json")
        .POST(BodyPublishers.ofString(body));
  }
}
