package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs.current;
import static com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs.place;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.CitationResponse;
import com.agentlab.research.api.model.ReportResponse;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.api.model.WeatherSourceResponse;
import com.agentlab.research.infrastructure.engine.ToolError;

import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class WeatherQuestionBusinessTest extends BusinessTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  WeatherQuestionBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerWeatherQuestionCitingResolvedPlace() {
    // given
    openMeteo.stubGeocode(
        "Lisbon",
        place("Lisbon", "Lisbon", "Portugal", "PT", "38.71667", "-9.13333", 517802),
        place("Lisbon", "Maine", "United States", "US", "44.03146", "-70.10450", 9183));
    openMeteo.stubCurrent(
        "38.71667", current("Europe/Lisbon", "2026-12-17T09:30", "14.2", "0.0", "11.5", 3));
    anthropic.stubConversation(
        toolUse("toolu_1", "weather", "{\"place\":\"Lisbon\"}"),
        toolUse(
            "toolu_2",
            "final_answer",
            "{\"answer\":\"It is 14.2 °C and overcast in Lisbon.\",\"citations\":[0]}"));

    // when
    var response = ask("What is the weather in Lisbon now?");

    // then
    var expected =
        new ResearchResponse(
            RunOutcome.ANSWERED,
            null,
            response.runId(),
            new ReportResponse(
                "It is 14.2 °C and overcast in Lisbon.",
                List.of(new CitationResponse(0)),
                List.of(
                    new WeatherSourceResponse(
                        "open-meteo.com",
                        "Lisbon, Lisbon, PT",
                        "Portugal",
                        new BigDecimal("38.71667"),
                        new BigDecimal("-9.13333"),
                        null,
                        FETCHED_AT))));
    assertThat(response).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void shouldReturnCodedErrorResultAndContinueWhenPlaceHasNoMatch() {
    // given
    openMeteo.stubGeocode("Atlantis");
    anthropic.stubConversation(
        toolUse("toolu_1", "weather", "{\"place\":\"Atlantis\"}"),
        endTurn("I could not find Atlantis."));

    // when
    var response = ask("What is the weather in Atlantis?");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.INVALID_ANSWER);
    var requests = anthropic.messageRequests();
    assertThat(requests).hasSize(2);
    var messages = requests.get(1).get("messages");
    var toolResult = messages.get(messages.size() - 1).get("content").get(0);
    assertThat(JSON.readValue(toolResult.get("content").asString(), ToolError.class))
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0102",
                "No place matches Atlantis",
                "Check the spelling, or add the country after a comma, as in Paris, FR."));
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
