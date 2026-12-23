package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;

import com.agentlab.newsdesk.api.model.ApiError;
import com.agentlab.newsdesk.api.model.DigestRunResponse;
import com.agentlab.newsdesk.test.config.WireMockProperties;
import com.agentlab.newsdesk.test.model.Reply;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;

import java.time.Duration;
import java.util.UUID;

import org.jooq.DSLContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class BusinessTest {

  protected static final String PRIMARY = "claude-opus-5-5";
  protected static final String FALLBACK = "claude-sonnet-5-5";

  protected final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());
  private final RestClient client;

  protected BusinessTest(int port) {
    this.client = RestClient.create("http://localhost:" + port);
  }

  @DynamicPropertySource
  static void wireMock(DynamicPropertyRegistry registry) {
    WireMockProperties.register(registry);
    WireMockProperties.registerDatabase(registry);
  }

  @Autowired private CircuitBreaker modelCircuitBreaker;
  @Autowired protected DSLContext database;

  @BeforeEach
  void startClean() {
    database.execute("DELETE FROM agentlab_checkpoints.run_claim");
    database.execute("DELETE FROM newsdesk.stored_digest");
    database.execute("DELETE FROM newsdesk.digest_message");
    database.execute("DELETE FROM newsdesk.digest_request_count");
    database.execute("DELETE FROM newsdesk.daily_message_attempt");
    resetModel();
  }

  protected void resetModel() {
    SharedWireMock.server().resetAll();
    anthropic.delayEveryReply(Duration.ZERO);
    modelCircuitBreaker.reset();
  }

  @AfterEach
  void failOnUnrecordedRequests() {
    anthropic.failOnUnrecordedRequests();
  }

  protected DigestRunResponse digestOf(String date) {
    return send("{\"date\":\"%s\"}".formatted(date)).run();
  }

  protected DigestRunResponse baselineOf(String date) {
    return send("{\"date\":\"%s\",\"variant\":\"baseline\"}".formatted(date)).run();
  }

  protected DigestRunResponse routeOf(String date) {
    return send("{\"date\":\"%s\",\"variant\":\"route\"}".formatted(date)).run();
  }

  protected DigestRunResponse parallelOf(String date) {
    return send("{\"date\":\"%s\",\"variant\":\"parallel\"}".formatted(date)).run();
  }

  protected DigestRunResponse orchestratorOf(String date) {
    return send("{\"date\":\"%s\",\"variant\":\"orchestrator-workers\"}".formatted(date)).run();
  }

  protected UUID outageAfterTheFirstStage() {
    return outageAfter("{\"date\":\"2026-02-10\"}", endTurn(selected(3)));
  }

  protected UUID outageAfter(String request, String... replies) {
    anthropic.stubConversationFor(PRIMARY, replies);
    anthropic.stubFailureFor(PRIMARY, 503);
    anthropic.stubFailureFor(FALLBACK, 503);
    return endedByAnOutage(request);
  }

  protected UUID endedByAnOutage(String request) {
    var reply = send(request);
    resetModel();
    return UUID.fromString(reply.error().details().errors().get("runId").getFirst());
  }

  protected void leaseUntil(String fromNow) {
    database.execute(
        "UPDATE agentlab_checkpoints.run_claim SET lease_until = now() + ?::interval", fromNow);
  }

  protected Reply send(String body) {
    return client
        .post()
        .uri("/v1/digests")
        .contentType(MediaType.APPLICATION_JSON)
        .body(body)
        .exchange((request, reply) -> {
          var status = reply.getStatusCode().value();
          return status == HttpStatus.OK.value()
              ? new Reply(status, reply.bodyTo(DigestRunResponse.class), null)
              : new Reply(status, null, reply.bodyTo(ApiError.class));
        });
  }

  protected String systemPrompt(int request) {
    return anthropic.messageRequests().get(request).at("/system/0/text").asString();
  }

  protected String userMessage(int request) {
    var content = anthropic.messageRequests().get(request).at("/messages/0/content");
    return content.isString() ? content.asString() : content.at("/0/text").asString();
  }

  protected DigestRunResponse evaluatorOf(String date) {
    return send("{\"date\":\"%s\",\"variant\":\"evaluator-optimizer\"}".formatted(date)).run();
  }
}
