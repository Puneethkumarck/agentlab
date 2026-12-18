package com.agentlab.research;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.PROVIDER;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.RATE_DATE;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_REVISION;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_TITLE;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_URL;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.WIKIPEDIA;
import static com.agentlab.research.test.recording.RecordedScenario.MULTI_TOOL;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.recording.ModelRecordings;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.api.model.CitationResponse;
import com.agentlab.research.api.model.ExchangeRateSourceResponse;
import com.agentlab.research.api.model.ReportResponse;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.api.model.WeatherSourceResponse;
import com.agentlab.research.api.model.WikipediaSourceResponse;
import com.agentlab.research.test.recording.RecordedAnswer;
import com.agentlab.research.test.recording.RecordedSources;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class MultiToolQuestionBusinessTest extends BusinessTest {

  MultiToolQuestionBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerFromThreeToolsCalledInOneTurnCitingEachSource() {
    // given
    var recording = ModelRecordings.resource(MULTI_TOOL.id());
    var recorded = RecordedAnswer.of(recording);
    MULTI_TOOL.stub(SharedWireMock.server());
    anthropic.replay(recording);

    // when
    var response = ask(MULTI_TOOL.question());

    // then
    var sources =
        RecordedSources.inCallOrder(
            recording,
            Map.of(
                "wiki_page",
                new WikipediaSourceResponse(
                    WIKIPEDIA, OCEANARIUM_TITLE, OCEANARIUM_URL, OCEANARIUM_REVISION, FETCHED_AT),
                "weather",
                new WeatherSourceResponse(
                    "open-meteo.com",
                    "Lisbon, Lisbon, PT",
                    "Portugal",
                    new BigDecimal("38.71667"),
                    new BigDecimal("-9.13333"),
                    null,
                    FETCHED_AT),
                "exchange_rate",
                new ExchangeRateSourceResponse(
                    PROVIDER, "NOK/EUR", new BigDecimal("0.0851"), RATE_DATE, FETCHED_AT)));
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.ANSWERED,
                null,
                response.runId(),
                new ReportResponse(
                    recorded.answer(),
                    recorded.citations().stream().map(CitationResponse::new).toList(),
                    sources),
                null));
    assertThat(anthropic.messageRequests()).hasSize(recording.replies().size());
  }
}
