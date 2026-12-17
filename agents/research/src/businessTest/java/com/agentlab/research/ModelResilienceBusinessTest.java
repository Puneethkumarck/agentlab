package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withThinking;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.ApiError;
import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.ResearchResponse;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;

class ModelResilienceBusinessTest extends BusinessTest {

  private static final String QUESTION = "What is 100 NOK in EUR today?";
  private static final String PRIMARY = "claude-opus-5-5";
  private static final String FALLBACK = "claude-sonnet-5-5";
  private static final int ATTEMPTS = 4;
  private static final String DOCS =
      "https://github.com/Puneethkumarck/agentlab/blob/main/agents/research/ERRORS.md#";

  ModelResilienceBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerFromFallbackWhenPrimaryFailsMidRun() {
    // given
    frankfurter.stubLatestRate("NOK", "EUR", "2026-12-16", "0.0851");
    anthropic.stubConversationFor(
        PRIMARY,
        withThinking(
            toolUse("toolu_1", "exchange_rate", "{\"from\":\"NOK\",\"to\":\"EUR\",\"amount\":100}"),
            "The user wants a conversion.",
            "sig-primary"));
    anthropic.stubFailureFor(PRIMARY, 500);
    anthropic.stubConversationFor(
        FALLBACK,
        toolUse(
            "toolu_2", "final_answer", "{\"answer\":\"100 NOK is 8.51 EUR.\",\"citations\":[0]}"));

    // when
    var response = ask();

    // then
    assertThat(response.status()).isEqualTo(HttpStatus.OK.value());
    assertThat(response.research().outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(response.research().report().answer()).isEqualTo("100 NOK is 8.51 EUR.");
    var primary = anthropic.messageRequestsFor(PRIMARY);
    assertThat(primary).hasSize(1 + ATTEMPTS);
    assertThat(contentTypes(primary.get(1))).contains("thinking");
    var fallback = anthropic.messageRequestsFor(FALLBACK);
    assertThat(fallback).hasSize(1);
    var request = fallback.getFirst();
    assertThat(contentTypes(request))
        .contains("tool_use", "tool_result")
        .doesNotContain("thinking");
    assertThat(request.get("max_tokens").asInt()).isEqualTo(8192);
    assertThat(request.get("output_config").get("effort").asString()).isEqualTo("medium");
    assertThat(request.get("tool_choice").get("type").asString()).isEqualTo("auto");
    assertThat(request.get("tools").valueStream().map(tool -> tool.get("name").asString()))
        .contains("exchange_rate", "final_answer");
  }

  @Test
  void shouldEndRunAsModelRefusedWithoutRepairOrFallback() {
    // given
    anthropic.stubConversationFor(PRIMARY, refusal());

    // when
    var response = ask();

    // then
    assertThat(response.status()).isEqualTo(HttpStatus.OK.value());
    assertThat(response.research())
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.MODEL_REFUSED, "AGL-RES-0011", response.research().runId(), null, null));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldAnswerServiceUnavailableWithRunIdWhenBothModelsAreDown() {
    // given
    anthropic.stubFailureFor(PRIMARY, 503);
    anthropic.stubFailureFor(FALLBACK, 503);

    // when
    var response = ask();

    // then
    assertThat(response.status()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE.value());
    var runIds = response.error().details().errors().get("runId");
    assertThat(runIds).singleElement().satisfies(runId -> UUID.fromString(runId));
    assertThat(response.error())
        .usingRecursiveComparison()
        .isEqualTo(
            new ApiError(
                "AGL-RES-0002",
                "Service Unavailable",
                "The model is unavailable; retry later",
                new ApiError.Detail(
                    DOCS + "agl-res-0002", java.util.Map.of("runId", List.of(runIds.getFirst())))));
    assertThat(anthropic.messageRequestsFor(PRIMARY)).hasSize(ATTEMPTS);
    assertThat(anthropic.messageRequestsFor(FALLBACK)).hasSize(ATTEMPTS);
  }

  @Test
  void shouldAnswerSanitisedServerErrorWithoutRetryWhenModelRejectsRequest() {
    // given
    anthropic.stubFailure(400);

    // when
    var response = ask();

    // then
    assertThat(response.status()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
    assertThat(response.error())
        .usingRecursiveComparison()
        .isEqualTo(
            new ApiError(
                "AGL-RES-0004",
                "Internal Server Error",
                "Internal Server Error",
                new ApiError.Detail(DOCS + "agl-res-0004", null)));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  private Reply ask() {
    return client
        .post()
        .uri("/v1/questions")
        .body(new AskQuestionRequest(QUESTION))
        .exchange((request, reply) -> {
          var status = reply.getStatusCode().value();
          return status == HttpStatus.OK.value()
              ? new Reply(status, reply.bodyTo(ResearchResponse.class), null)
              : new Reply(status, null, reply.bodyTo(ApiError.class));
        });
  }

  private static List<String> contentTypes(JsonNode request) {
    return StreamSupport.stream(request.get("messages").spliterator(), false)
        .flatMap(message -> message.get("content").valueStream())
        .map(block -> block.path("type").asString())
        .toList();
  }

  private record Reply(int status, ResearchResponse research, ApiError error) {}
}
