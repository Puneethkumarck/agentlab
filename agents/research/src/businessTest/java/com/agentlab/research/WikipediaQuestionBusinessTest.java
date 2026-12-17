package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.fixtures.ToolResultFixtures.unfenced;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_EXTRACT;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_REVISION;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_TITLE;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_URL;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.WIKIPEDIA;
import static com.agentlab.research.test.stubs.wikipedia.WikipediaStubs.article;
import static com.agentlab.research.test.stubs.wikipedia.WikipediaStubs.hit;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.CitationResponse;
import com.agentlab.research.api.model.ReportResponse;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.api.model.WikipediaSourceResponse;
import com.agentlab.research.infrastructure.engine.ToolError;
import com.agentlab.research.infrastructure.engine.WikipediaSearchToolResult;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class WikipediaQuestionBusinessTest extends BusinessTest {

  private static final String QUESTION = "When was the Lisbon Oceanarium opened?";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  WikipediaQuestionBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerTopicQuestionCitingFetchedArticle() {
    // given
    wikipedia.stubSearch("Lisbon Oceanarium", hit(OCEANARIUM_TITLE, "an aquarium in Lisbon"));
    wikipedia.stubPage(
        OCEANARIUM_TITLE,
        article(OCEANARIUM_TITLE, OCEANARIUM_URL, OCEANARIUM_REVISION, OCEANARIUM_EXTRACT));
    anthropic.stubConversation(
        toolUse("toolu_1", "wiki_search", "{\"query\":\"Lisbon Oceanarium\"}"),
        toolUse("toolu_2", "wiki_page", "{\"title\":\"Lisbon Oceanarium\"}"),
        toolUse(
            "toolu_3",
            "final_answer",
            "{\"answer\":\"It opened on 22 May 1998.\",\"citations\":[0]}"));

    // when
    var response = ask();

    // then
    var expected =
        new ResearchResponse(
            RunOutcome.ANSWERED,
            null,
            response.runId(),
            new ReportResponse(
                "It opened on 22 May 1998.",
                List.of(new CitationResponse(0)),
                List.of(
                    new WikipediaSourceResponse(
                        WIKIPEDIA,
                        OCEANARIUM_TITLE,
                        OCEANARIUM_URL,
                        OCEANARIUM_REVISION,
                        FETCHED_AT))),
            null);
    assertThat(response).usingRecursiveComparison().isEqualTo(expected);
    assertThat(anthropic.messageRequests()).hasSize(3);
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
    var response = ask();

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(lastToolResult())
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
    var response = ask();

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(lastToolResult())
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0106",
                "There is no tool named teleport",
                "Use only these tools: exchange_rate, wiki_search, wiki_page, weather, final_answer."));
  }

  private ToolError lastToolResult() {
    assertThat(anthropic.messageRequests()).hasSize(2);
    return toolResult(1, ToolError.class);
  }

  private <T> T toolResult(int request, Class<T> type) {
    var messages = anthropic.messageRequests().get(request).get("messages");
    var toolResult = messages.get(messages.size() - 1).get("content").get(0);
    return JSON.readValue(unfenced(toolResult.get("content").asString()), type);
  }

  private ResearchResponse ask() {
    return client
        .post()
        .uri("/v1/questions")
        .body(new AskQuestionRequest(QUESTION))
        .retrieve()
        .body(ResearchResponse.class);
  }
}
