package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_REVISION;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_TITLE;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_URL;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.WIKIPEDIA;
import static com.agentlab.research.test.recording.RecordedScenario.WIKIPEDIA_ARTICLE;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.recording.ModelRecordings;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.platform.tool.ToolError;
import com.agentlab.research.api.model.CitationResponse;
import com.agentlab.research.api.model.ReportResponse;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.api.model.WikipediaSourceResponse;
import com.agentlab.research.infrastructure.engine.WikipediaSearchToolResult;
import com.agentlab.research.test.recording.RecordedAnswer;
import com.agentlab.research.test.recording.RecordedCalls;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class WikipediaQuestionBusinessTest extends BusinessTest {

  private static final String QUESTION = "When was the Lisbon Oceanarium opened?";

  WikipediaQuestionBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerTopicQuestionCitingFetchedArticle() {
    // given
    var recording = ModelRecordings.resource(WIKIPEDIA_ARTICLE.id());
    var recorded = RecordedAnswer.of(recording);
    WIKIPEDIA_ARTICLE.stub(SharedWireMock.server());
    anthropic.replay(recording);

    // when
    var response = ask(WIKIPEDIA_ARTICLE.question());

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
                    new WikipediaSourceResponse(
                        WIKIPEDIA,
                        OCEANARIUM_TITLE,
                        OCEANARIUM_URL,
                        OCEANARIUM_REVISION,
                        FETCHED_AT))),
            null);
    assertThat(response).usingRecursiveComparison().isEqualTo(expected);
    assertThat(anthropic.messageRequests()).hasSize(recording.replies().size());
    assertThat(RecordedCalls.searchQueries(recording))
        .singleElement()
        .satisfies(query -> assertThat(wikipedia.searchRequestCount(query)).isEqualTo(1));
    assertThat(toolResult(1, WikipediaSearchToolResult[].class))
        .containsExactly(new WikipediaSearchToolResult(OCEANARIUM_TITLE, "an aquarium in Lisbon"));
  }

  @Test
  void shouldReturnCodedErrorResultAndContinueWhenWikipediaIsDown() {
    // given
    wikipedia.stubPage("Lisbon Oceanarium", aResponse().withStatus(503));
    anthropic.stubConversation(
        toolUse("toolu_1", "wiki_page", "{\"title\":\"Lisbon Oceanarium\"}"),
        toolUse(
            "toolu_2",
            "final_answer",
            "{\"notAnswerable\":\"when the Lisbon Oceanarium opened\"}"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(anthropic.messageRequests()).hasSize(2);
    assertThat(toolResult(1, ToolError.class))
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0103",
                "Wikipedia is unavailable for the page request",
                "The source is down after retries. Do not call it again with the same arguments."));
  }

  @Test
  void shouldReturnCodedErrorResultAndContinueWhenToolIsUnknown() {
    // given
    anthropic.stubConversation(
        toolUse("toolu_1", "teleport", "{}"),
        toolUse("toolu_2", "final_answer", "{\"notAnswerable\":\"the question\"}"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(anthropic.messageRequests()).hasSize(2);
    assertThat(toolResult(1, ToolError.class))
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0106",
                "There is no tool named teleport",
                "Use only these tools: exchange_rate, final_answer, weather, wiki_page, wiki_search."));
  }
}
