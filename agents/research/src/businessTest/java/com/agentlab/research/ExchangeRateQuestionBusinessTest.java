package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.PROVIDER;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.RATE_DATE;
import static com.agentlab.research.test.fixtures.ToolResultFixtures.unfenced;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.CitationResponse;
import com.agentlab.research.api.model.ExchangeRateSourceResponse;
import com.agentlab.research.api.model.ReportResponse;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.infrastructure.engine.ExchangeRateToolResult;

import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;

@ExtendWith(OutputCaptureExtension.class)
class ExchangeRateQuestionBusinessTest extends BusinessTest {

  private static final String QUESTION = "What is 100 NOK in EUR today?";
  private static final JsonMapper JSON = JsonMapper.builder().findAndAddModules().build();

  ExchangeRateQuestionBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void scriptConversation() {
    frankfurter.stubLatestRate("NOK", "EUR", "2026-12-16", "0.0851");
    anthropic.stubConversation(
        toolUse("toolu_1", "exchange_rate", "{\"from\":\"NOK\",\"to\":\"EUR\",\"amount\":100}"),
        toolUse(
            "toolu_2", "final_answer", "{\"answer\":\"100 NOK is 8.51 EUR.\",\"citations\":[0]}"));
  }

  @Test
  void shouldAnswerWithCitedExchangeRateSource() {
    // when
    var response = ask(QUESTION);

    // then
    var expected =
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
            null);
    assertThat(response).usingRecursiveComparison().isEqualTo(expected);
    assertThat(anthropic.messageRequests()).hasSize(2);
  }

  @Test
  void shouldReturnConversionComputedByCodeToModel() {
    // when
    ask(QUESTION);

    // then
    var toolResult =
        anthropic.messageRequests().get(1).get("messages").get(2).get("content").get(0);
    var content =
        JSON.readValue(
            unfenced(toolResult.get("content").asString()), ExchangeRateToolResult.class);
    assertThat(content)
        .usingRecursiveComparison()
        .isEqualTo(
            new ExchangeRateToolResult(
                0,
                "NOK/EUR",
                new BigDecimal("0.0851"),
                RATE_DATE,
                new BigDecimal("100"),
                new BigDecimal("8.51")));
  }

  @Test
  void shouldSendPinnedModelWithMaxTokensEffortAndAutoToolChoiceOnly() {
    // when
    ask(QUESTION);

    // then
    assertThat(anthropic.messageRequests())
        .hasSize(2)
        .allSatisfy(request -> {
          assertThat(request.get("model").asString()).isEqualTo("claude-opus-5-5");
          assertThat(request.get("max_tokens").asInt()).isEqualTo(8192);
          assertThat(request.get("output_config").get("effort").asString()).isEqualTo("medium");
          assertThat(request.get("tool_choice").get("type").asString()).isEqualTo("auto");
          assertThat(request.has("temperature")).isFalse();
          assertThat(request.has("top_p")).isFalse();
          assertThat(request.has("top_k")).isFalse();
        });
  }

  @Test
  void shouldOfferFinalAnswerWithFlatAnswerCitationsAndNotAnswerableSchema() {
    // when
    ask(QUESTION);

    // then
    var tools = anthropic.messageRequests().getFirst().get("tools");
    var finalAnswer =
        tools
            .valueStream()
            .filter(tool -> tool.get("name").asString().equals("final_answer"))
            .findFirst()
            .orElseThrow();
    assertThat(finalAnswer.get("input_schema").get("properties").propertyNames())
        .containsExactlyInAnyOrder("answer", "citations", "notAnswerable");
  }

  @Test
  void shouldRecordPromptVersionsWithRunId(CapturedOutput output) {
    // when
    var response = ask(QUESTION);

    // then
    assertThat(output.getOut())
        .contains("run " + response.runId() + " prompts research-system@v5 research-question@v2");
  }

  private ResearchResponse ask(String question) {
    return client
        .post()
        .uri("/v1/questions")
        .body(new AskQuestionRequest(question))
        .retrieve()
        .body(ResearchResponse.class);
  }
}
