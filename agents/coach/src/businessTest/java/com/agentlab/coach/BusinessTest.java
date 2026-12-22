package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.AnswerFixtures.fullAnswer;
import static com.agentlab.coach.test.fixtures.AnswerFixtures.markedAsMaking;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.summary;

import com.agentlab.coach.api.model.ApiError;
import com.agentlab.coach.api.model.ReviewResponse;
import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.coach.test.config.CoachClient;
import com.agentlab.coach.test.config.TestProperties;
import com.agentlab.coach.test.fixtures.AnswerFixtures;
import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class BusinessTest {

  private static final JsonMapper JSON = new JsonMapper();

  protected final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());
  protected final CoachClient coach;
  protected final String learner = "learner-" + UUID.randomUUID();

  @Autowired private CircuitBreaker modelCircuitBreaker;

  protected BusinessTest(int port) {
    this.coach = new CoachClient(port);
  }

  @DynamicPropertySource
  static void settings(DynamicPropertyRegistry registry) {
    TestProperties.register(registry);
    TestProperties.registerModel(registry);
  }

  @BeforeEach
  protected void forgetEarlierModelCalls() {
    SharedWireMock.server().resetAll();
    modelCircuitBreaker.reset();
  }

  protected SessionResponse aSessionOfThreeTurnsWithASummaryOfTheFirst(String material) {
    anthropic.stubConversation(
        reply("toolu_1", "Reply 1."),
        reply("toolu_2", "Reply 2."),
        summary("What was said."),
        reply("toolu_3", "Reply 3."));
    var session = coach.open(learner);
    coach.send(session, "Message 1.", material);
    coach.sendMessages(session, 2, 3);
    return session;
  }

  protected ReviewResponse review(String question, int asking, int keyPointsMade) {
    var asked = AnswerFixtures.question(question);
    forgetEarlierModelCalls();
    anthropic.stubConversation(markedAsMaking(asked, keyPointsMade));
    return coach.answer(learner, question, asking, fullAnswer(asked)).review();
  }

  protected JsonNode toolResult(int request) {
    var messages = anthropic.messageRequests().get(request).get("messages");
    var results = messages.get(messages.size() - 1).get("content");
    return JSON.readTree(Fence.unwrap(results.get(results.size() - 1).get("content").asString()));
  }

  protected String body(String path) {
    return coach.http().get().uri(path).retrieve().body(String.class);
  }

  protected ResponseEntity<ApiError> refused(HttpMethod method, String path) {
    return coach.refused(method, path);
  }

  protected ResponseEntity<ApiError> refusedAccepting(MediaType accepted, String path) {
    return coach
        .http()
        .get()
        .uri(path)
        .accept(accepted)
        .exchange((request, response) ->
            ResponseEntity.status(response.getStatusCode())
                .body(JSON.readValue(response.getBody(), ApiError.class)));
  }
}
