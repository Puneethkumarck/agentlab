package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.emptyReply;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.infrastructure.engine.ToolError;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class EmptyReplyBusinessTest extends BusinessTest {

  private static final String QUESTION = "What is the BTC/EUR rate?";
  private static final String MISSING_PART = "the BTC/EUR exchange rate";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  EmptyReplyBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldRemindModelAfterEmptyReplyWithoutSendingItBack() {
    // given
    anthropic.stubConversation(
        emptyReply(),
        toolUse("toolu_1", "final_answer", "{\"notAnswerable\":\"" + MISSING_PART + "\"}"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.NOT_FOUND, "AGL-RES-0005", response.runId(), null, MISSING_PART));
    var messages = anthropic.messageRequests().get(1).get("messages");
    assertThat(messages.valueStream().map(message -> message.get("role").asString()))
        .doesNotContain("assistant");
    assertThat(reminder(messages))
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0108",
                "The reply ended without calling final_answer",
                "Call final_answer with the answer and the source numbers it rests on, or with"
                    + " only notAnswerable naming the part the sources cannot answer."));
  }

  @Test
  void shouldEndAsInvalidAnswerWhenModelRepliesEmptyTwice() {
    // given
    anthropic.stubConversation(emptyReply(), emptyReply());

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.INVALID_ANSWER, "AGL-RES-0001", response.runId(), null, null));
    assertThat(anthropic.messageRequests()).hasSize(2);
  }

  @Test
  void shouldCountEmptyReplyTokensAgainstRunBudget() {
    // given
    anthropic.stubConversation(withUsage(emptyReply(), 70000, 0), emptyReply());

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.BUDGET_EXHAUSTED, "AGL-RES-0007", response.runId(), null, null));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  private ResearchResponse ask(String question) {
    return client
        .post()
        .uri("/v1/questions")
        .body(new AskQuestionRequest(question))
        .retrieve()
        .body(ResearchResponse.class);
  }

  private static ToolError reminder(JsonNode messages) {
    var content = messages.get(messages.size() - 1).get("content");
    var text = content.isString() ? content.asString() : content.get(0).get("text").asString();
    return JSON.readValue(text, ToolError.class);
  }
}
