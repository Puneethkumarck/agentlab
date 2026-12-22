package com.agentlab.coach.test.config;

import com.agentlab.coach.api.model.AnswerQuestionRequest;
import com.agentlab.coach.api.model.AnswerResponse;
import com.agentlab.coach.api.model.ApiError;
import com.agentlab.coach.api.model.ForkSessionRequest;
import com.agentlab.coach.api.model.HintResponse;
import com.agentlab.coach.api.model.MemoryResponse;
import com.agentlab.coach.api.model.NextQuestionResponse;
import com.agentlab.coach.api.model.ProgressResponse;
import com.agentlab.coach.api.model.SendTurnRequest;
import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.coach.api.model.ShowHintRequest;
import com.agentlab.coach.api.model.TurnResponse;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

public final class CoachClient {

  private final RestClient client;

  public CoachClient(int port) {
    this.client =
        RestClient.builder()
            .baseUrl("http://localhost:" + port)
            .defaultStatusHandler(status -> true, (request, response) -> {})
            .build();
  }

  public RestClient http() {
    return client;
  }

  public SessionResponse open(String learner) {
    return client
        .post()
        .uri("/v1/learners/{learner}/sessions", learner)
        .retrieve()
        .body(SessionResponse.class);
  }

  public SessionResponse read(SessionResponse session) {
    return client.get().uri(path(session)).retrieve().body(SessionResponse.class);
  }

  public ResponseEntity<SessionResponse> forked(SessionResponse session, int afterTurn) {
    return forking(session, afterTurn).toEntity(SessionResponse.class);
  }

  public SessionResponse fork(SessionResponse session, int afterTurn) {
    return Objects.requireNonNull(forked(session, afterTurn).getBody());
  }

  public ResponseEntity<ApiError> refusedFork(SessionResponse session, int afterTurn) {
    return forking(session, afterTurn).toEntity(ApiError.class);
  }

  private RestClient.ResponseSpec forking(SessionResponse session, int afterTurn) {
    return client
        .post()
        .uri(path(session) + "/forks")
        .contentType(MediaType.APPLICATION_JSON)
        .body(new ForkSessionRequest(afterTurn))
        .retrieve();
  }

  public SessionResponse close(SessionResponse session) {
    return client.post().uri(path(session) + "/close").retrieve().body(SessionResponse.class);
  }

  public TurnResponse send(SessionResponse session, String message) {
    return send(session, message, null);
  }

  public TurnResponse send(SessionResponse session, String message, @Nullable String material) {
    return turn(path(session), new SendTurnRequest(message, material)).body(TurnResponse.class);
  }

  public void sendMessages(SessionResponse session, int first, int last) {
    IntStream.rangeClosed(first, last).forEach(number -> send(session, "Message " + number + "."));
  }

  public ResponseEntity<ApiError> refusedTurn(SessionResponse session, String message) {
    return refusedTurn(session, new SendTurnRequest(message, null));
  }

  public ResponseEntity<ApiError> refusedTurn(SessionResponse session, SendTurnRequest request) {
    return turn(path(session), request).toEntity(ApiError.class);
  }

  public ResponseEntity<ApiError> refused(HttpMethod method, String path) {
    return client.method(method).uri(path).retrieve().toEntity(ApiError.class);
  }

  public List<MemoryResponse> memories(String learner) {
    return client
        .get()
        .uri("/v1/learners/{learner}/memories", learner)
        .retrieve()
        .body(new ParameterizedTypeReference<>() {});
  }

  public NextQuestionResponse nextQuestion(String learner) {
    return client
        .get()
        .uri("/v1/learners/{learner}/questions/next", learner)
        .retrieve()
        .body(NextQuestionResponse.class);
  }

  public AnswerResponse answer(String learner, String question, int asking, String answer) {
    return post(learner, question, "answers", new AnswerQuestionRequest(asking, answer))
        .body(AnswerResponse.class);
  }

  public ResponseEntity<ApiError> refusedAnswer(String learner, String question, Object request) {
    return post(learner, question, "answers", request).toEntity(ApiError.class);
  }

  public ProgressResponse progress(String learner) {
    return client
        .get()
        .uri("/v1/learners/{learner}/progress", learner)
        .retrieve()
        .body(ProgressResponse.class);
  }

  public HintResponse hint(String learner, String question, int asking) {
    return post(learner, question, "hint", new ShowHintRequest(asking)).body(HintResponse.class);
  }

  public ResponseEntity<ApiError> refusedHint(String learner, String question, int asking) {
    return post(learner, question, "hint", new ShowHintRequest(asking)).toEntity(ApiError.class);
  }

  private RestClient.ResponseSpec post(
      String learner, String question, String what, Object request) {
    return client
        .post()
        .uri("/v1/learners/{learner}/questions/{question}/{what}", learner, question, what)
        .contentType(MediaType.APPLICATION_JSON)
        .body(request)
        .retrieve();
  }

  public ResponseEntity<Void> delete(String path) {
    return client.delete().uri(path).retrieve().toBodilessEntity();
  }

  public static String memoryPath(String learner, UUID memory) {
    return "/v1/learners/%s/memories/%s".formatted(learner, memory);
  }

  public static String path(SessionResponse session) {
    return path(session.learner(), session.id());
  }

  public static String path(String learner, UUID session) {
    return "/v1/learners/%s/sessions/%s".formatted(learner, session);
  }

  private RestClient.ResponseSpec turn(String session, SendTurnRequest request) {
    return client
        .post()
        .uri(session + "/turns")
        .contentType(MediaType.APPLICATION_JSON)
        .body(request)
        .retrieve();
  }
}
