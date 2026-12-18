package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.recording.RecordedScenario.WEATHER;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.recording.ModelRecordings;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.platform.tool.ToolError;
import com.agentlab.research.api.model.CitationResponse;
import com.agentlab.research.api.model.ReportResponse;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.api.model.WeatherSourceResponse;
import com.agentlab.research.test.recording.RecordedAnswer;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class WeatherQuestionBusinessTest extends BusinessTest {

  WeatherQuestionBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerWeatherQuestionCitingResolvedPlace() {
    // given
    var recording = ModelRecordings.resource(WEATHER.id());
    var recorded = RecordedAnswer.of(recording);
    WEATHER.stub(SharedWireMock.server());
    anthropic.replay(recording);

    // when
    var response = ask(WEATHER.question());

    // then
    var expected =
        new ResearchResponse(
            RunOutcome.ANSWERED,
            null,
            response.runId(),
            new ReportResponse(
                recorded.answer(),
                recorded.citations().stream().map(CitationResponse::new).toList(),
                List.of(
                    new WeatherSourceResponse(
                        "open-meteo.com",
                        "Lisbon, Lisbon, PT",
                        "Portugal",
                        new BigDecimal("38.71667"),
                        new BigDecimal("-9.13333"),
                        null,
                        FETCHED_AT))),
            null);
    assertThat(response).usingRecursiveComparison().isEqualTo(expected);
    assertThat(anthropic.messageRequests()).hasSize(recording.replies().size());
  }

  @Test
  void shouldReturnCodedErrorResultAndContinueWhenPlaceHasNoMatch() {
    // given
    openMeteo.stubGeocode("Atlantis");
    anthropic.stubConversation(
        toolUse("toolu_1", "weather", "{\"place\":\"Atlantis\"}"),
        toolUse("toolu_2", "final_answer", "{\"notAnswerable\":\"the weather in Atlantis\"}"));

    // when
    var response = ask("What is the weather in Atlantis?");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(anthropic.messageRequests()).hasSize(2);
    assertThat(toolResult(1, ToolError.class))
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0102",
                "No place matches Atlantis",
                "Check the spelling, or add the country after a comma, as in Paris, FR."));
  }

  @Test
  void shouldReturnCodedErrorResultAndContinueWhenDateIsOutOfRange() {
    // given
    anthropic.stubConversation(
        toolUse("toolu_1", "weather", "{\"place\":\"Lisbon\",\"date\":\"1939-12-31\"}"),
        toolUse(
            "toolu_2",
            "final_answer",
            "{\"notAnswerable\":\"the weather in Lisbon on 31 December 1939\"}"));

    // when
    var response = ask("What was the weather in Lisbon on 31 December 1939?");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(anthropic.messageRequests()).hasSize(2);
    assertThat(toolResult(1, ToolError.class))
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0101",
                "date 1939-12-31 is outside 1940-01-01 to 2026-12-31",
                "Correct the argument and call the tool again."));
    assertThat(openMeteo.geocodeRequestCount("Lisbon")).isZero();
  }
}
