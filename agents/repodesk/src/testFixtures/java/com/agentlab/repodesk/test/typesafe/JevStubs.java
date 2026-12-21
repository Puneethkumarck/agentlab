package com.agentlab.repodesk.test.typesafe;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.awaitility.Awaitility.await;

import com.agentlab.platform.test.recording.ModelRecording;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.MappingBuilder;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;

@RequiredArgsConstructor
public final class JevStubs {

  public static final String API_KEY = "typesafe-stand-in-key";

  public static final String PATH = "/v1/systemone";
  private static final String SCENARIO = "jev";
  private static final Duration PATIENCE = Duration.ofSeconds(15);
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final WireMockServer server;

  public void decides(String option) {
    server.stubFor(request().willReturn(decision(option)));
  }

  public void replay(ModelRecording recording) {
    server.stubFor(request().willReturn(okJson(recording.bodies().getFirst())));
  }

  public void decidesAbout(String text, String option) {
    server.stubFor(
        request().withRequestBody(containing(text)).atPriority(1).willReturn(decision(option)));
  }

  public void failsAbout(String text, int status) {
    server.stubFor(
        request().withRequestBody(containing(text)).atPriority(1).willReturn(failure(status)));
  }

  public void decidesSlowly(String option, Duration delay) {
    server.stubFor(
        request().willReturn(decision(option).withFixedDelay(Math.toIntExact(delay.toMillis()))));
  }

  public void holdsBack(Duration delay) {
    decidesSlowly("ignore", delay);
  }

  public void fails(int status) {
    server.stubFor(request().willReturn(failure(status)));
  }

  public void failsOnceThenDecides(int status, String option) {
    server.stubFor(
        request()
            .inScenario(SCENARIO)
            .whenScenarioStateIs(STARTED)
            .willSetStateTo("back")
            .willReturn(failure(status)));
    server.stubFor(
        request().inScenario(SCENARIO).whenScenarioStateIs("back").willReturn(decision(option)));
  }

  public void refusesRepeating(String text) {
    server.stubFor(
        request()
            .willReturn(
                aResponse()
                    .withStatus(422)
                    .withHeader("Content-Type", "application/json")
                    .withBody(
                        "{\"detail\":[{\"type\":\"too_long\",\"loc\":[\"state\"],\"msg\":\"%1$s\",\"input\":\"%1$s\"}]}"
                            .formatted(text))));
  }

  public List<JsonNode> requests() {
    return server.findAll(postRequestedFor(urlPathEqualTo(PATH))).stream()
        .map(request -> JSON.readTree(request.getBodyAsString()))
        .toList();
  }

  public void awaitRequests(int count) {
    await().atMost(PATIENCE).until(() -> requests().size() >= count);
  }

  private static MappingBuilder request() {
    return post(urlPathEqualTo(PATH)).withHeader("Authorization", equalTo("Bearer " + API_KEY));
  }

  private static ResponseDefinitionBuilder decision(String option) {
    return okJson(
        """
        {"model":"jev-1.16.0",
         "answers":{"action":{"type":"choice","choice":"%s","confidence":0.9,
           "probabilities":{"answer":0.25,"offer":0.25,"ignore":0.5}}},
         "usage":{"input_tokens":500,"output_tokens":38}}
        """
            .formatted(option));
  }

  private static ResponseDefinitionBuilder failure(int status) {
    return aResponse()
        .withStatus(status)
        .withHeader("Content-Type", "application/json")
        .withBody("{\"detail\":{\"error_type\":\"failed\",\"message\":\"failed\"}}");
  }
}
