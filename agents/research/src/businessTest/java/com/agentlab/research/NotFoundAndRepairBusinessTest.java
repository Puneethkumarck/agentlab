package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.PROVIDER;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.RATE_DATE;
import static com.agentlab.research.test.fixtures.ToolResultFixtures.unfenced;
import static com.agentlab.research.test.stubs.wikipedia.WikipediaStubs.article;
import static com.agentlab.research.test.stubs.wikipedia.WikipediaStubs.hit;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.ApiError;
import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.CitationResponse;
import com.agentlab.research.api.model.ExchangeRateSourceResponse;
import com.agentlab.research.api.model.ReportResponse;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.infrastructure.engine.ToolError;

import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;

class NotFoundAndRepairBusinessTest extends BusinessTest {

  private static final String RATE_QUESTION = "What is 100 NOK in EUR today?";
  private static final String RATE_CALL = "{\"from\":\"NOK\",\"to\":\"EUR\",\"amount\":100}";
  private static final String UNFETCHED_CITATION =
      "{\"answer\":\"100 NOK is 8.51 EUR.\",\"citations\":[3]}";
  private static final String DOCS =
      "https://github.com/Puneethkumarck/agentlab/blob/main/agents/research/ERRORS.md#agl-res-0003";
  private static final String NO_CITATION = "{\"answer\":\"100 NOK is 8.51 EUR.\"}";
  private static final String REPAIR_FIX =
      "Call final_answer again with the problems fixed: cite only source numbers that tool results"
          + " returned, or give only notAnswerable naming the part the sources cannot answer.";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  NotFoundAndRepairBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldBeNotFoundNamingUnanswerablePartOfHalfAnswerableQuestion() {
    // given
    wikipedia.stubSearch("Lisbon population", hit("Lisbon", "capital of Portugal"));
    wikipedia.stubPage(
        "Lisbon",
        article(
            "Lisbon",
            "https://en.wikipedia.org/wiki/Lisbon",
            1L,
            "Lisbon has a population of 567,131."));
    anthropic.stubConversation(
        toolUse("toolu_1", "wiki_search", "{\"query\":\"Lisbon population\"}"),
        toolUse("toolu_2", "wiki_page", "{\"title\":\"Lisbon\"}"),
        toolUse("toolu_3", "final_answer", "{\"notAnswerable\":\"the BTC/EUR exchange rate\"}"));

    // when
    var response = ask("What is the population of Lisbon and the BTC/EUR rate?");

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.NOT_FOUND,
                "AGL-RES-0005",
                response.runId(),
                null,
                "the BTC/EUR exchange rate"));
  }

  @Test
  void shouldAnswerAfterRepairingCitationToUnfetchedSource() {
    // given
    frankfurter.stubLatestRate("NOK", "EUR", "2026-12-16", "0.0851");
    anthropic.stubConversation(
        toolUse("toolu_1", "exchange_rate", RATE_CALL),
        toolUse("toolu_2", "final_answer", UNFETCHED_CITATION),
        toolUse(
            "toolu_3", "final_answer", "{\"answer\":\"100 NOK is 8.51 EUR.\",\"citations\":[0]}"));

    // when
    var response = ask(RATE_QUESTION);

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.ANSWERED,
                null,
                response.runId(),
                new ReportResponse(
                    "100 NOK is 8.51 EUR.",
                    List.of(new CitationResponse(0)),
                    List.of(
                        new ExchangeRateSourceResponse(
                            PROVIDER, "NOK/EUR", new BigDecimal("0.0851"), RATE_DATE, FETCHED_AT))),
                null));
    assertThat(anthropic.messageRequests()).hasSize(3);
    assertThat(repairResult(2))
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0108", "Citation 3 points to no source fetched in this run", REPAIR_FIX));
  }

  @Test
  void shouldBeInvalidAnswerWhenRepairedAnswerStillBreaksRules() {
    // given
    anthropic.stubConversation(
        toolUse("toolu_1", "final_answer", NO_CITATION),
        toolUse("toolu_2", "final_answer", NO_CITATION));

    // when
    var response = ask(RATE_QUESTION);

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.INVALID_ANSWER, "AGL-RES-0001", response.runId(), null, null));
    assertThat(anthropic.messageRequests()).hasSize(2);
    assertThat(repairResult(1))
        .isEqualTo(ToolError.of("AGL-RES-0108", "The answer cites no source", REPAIR_FIX));
  }

  @Test
  void shouldRemindModelOnceWhenReplyEndsWithoutFinalAnswer() {
    // given
    anthropic.stubConversation(
        endTurn("BTC/EUR is not something I can look up."),
        toolUse("toolu_1", "final_answer", "{\"notAnswerable\":\"the BTC/EUR exchange rate\"}"));

    // when
    var response = ask("What is the BTC/EUR rate?");

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.NOT_FOUND,
                "AGL-RES-0005",
                response.runId(),
                null,
                "the BTC/EUR exchange rate"));
    var messages = anthropic.messageRequests().get(1).get("messages");
    var reminder = messages.get(messages.size() - 1).get("content").asString();
    assertThat(JSON.readValue(reminder, ToolError.class))
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0108",
                "The reply ended without calling final_answer",
                "Call final_answer with the answer and the source numbers it rests on, or with"
                    + " only notAnswerable naming the part the sources cannot answer."));
  }

  @Test
  void shouldRejectEmptyQuestionBeforeAnyModelCall() {
    // when
    var reply = askExpectingError("");

    // then
    assertThat(reply)
        .usingRecursiveComparison()
        .isEqualTo(badRequest(Map.of("question", List.of("must not be blank"))));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldRejectOversizedQuestionBeforeAnyModelCall() {
    // when
    var reply = askExpectingError("a".repeat(2001));

    // then
    assertThat(reply)
        .usingRecursiveComparison()
        .isEqualTo(badRequest(Map.of("question", List.of("size must be between 0 and 2000"))));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  private ToolError repairResult(int request) {
    var messages = anthropic.messageRequests().get(request).get("messages");
    var toolResult = messages.get(messages.size() - 1).get("content").get(0);
    return JSON.readValue(unfenced(toolResult.get("content").asString()), ToolError.class);
  }

  private ResearchResponse ask(String question) {
    return client
        .post()
        .uri("/v1/questions")
        .body(new AskQuestionRequest(question))
        .retrieve()
        .body(ResearchResponse.class);
  }

  private Reply askExpectingError(String question) {
    return client
        .post()
        .uri("/v1/questions")
        .body(new AskQuestionRequest(question))
        .exchange((request, reply) ->
            new Reply(reply.getStatusCode().value(), reply.bodyTo(ApiError.class)));
  }

  private static Reply badRequest(Map<String, List<String>> errors) {
    return new Reply(
        HttpStatus.BAD_REQUEST.value(),
        new ApiError(
            "AGL-RES-0003",
            "Bad Request",
            "Request validation failed",
            new ApiError.Detail(DOCS, errors)));
  }

  private record Reply(int status, ApiError body) {}
}
