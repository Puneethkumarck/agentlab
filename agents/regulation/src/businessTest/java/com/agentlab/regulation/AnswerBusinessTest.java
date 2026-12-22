package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.TEST_CITED;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.answered;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.ended;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.inOneReply;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.searchFor;
import static com.agentlab.regulation.test.fixtures.ToolResultFixtures.DATE_READ;
import static com.agentlab.regulation.test.fixtures.ToolResultFixtures.DUTIES_FOUND;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult;
import com.agentlab.regulation.infrastructure.engine.SearchToolResult;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class AnswerBusinessTest extends BusinessTest {

  AnswerBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerWithTheProvisionThatWasRead() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(1)(a)"), claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
  }

  @Test
  void shouldAnswerWithAPointOfASearchResultShownWhole() {
    // given
    anthropic.stubConversation(
        searchFor("toolu_1", "test before the sale"), claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
    assertThat(toolResult(1, SearchToolResult.class))
        .returns(null, SearchToolResult::note)
        .extracting(result -> result.results().getFirst())
        .isEqualTo(DUTIES_FOUND);
  }

  @Test
  void shouldReadAPointWithEveryOpeningAboveIt() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(1)(b)(i)"), notFound("toolu_2", "the rest"));

    // when
    ask(QUESTION);

    // then
    assertThat(toolResult(1, ReadToolResult.class)).isEqualTo(DATE_READ);
  }

  @Test
  void shouldAnswerAfterReadingWhatItFirstCitedUnread() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:4(1)"),
        claims("toolu_2", "lantern:3(1)(a)"),
        read("toolu_3", "lantern:3(1)(a)"),
        claims("toolu_4", "lantern:3(1)(a)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
    var error = toolResult(2).get("error");
    assertThat(error.get("code").asString()).isEqualTo("AGL-REG-0108");
    assertThat(error.get("message").asString())
        .isEqualTo(
            "Claim 1 cites lantern:3(1)(a), which this run did not give you in full before the"
                + " answer");
  }

  @Test
  void shouldRefuseACitationToWhatWasReadInTheSameReply() {
    // given
    anthropic.stubConversation(
        inOneReply(read("toolu_1", "lantern:3(1)(a)"), claims("toolu_2", "lantern:3(1)(a)")),
        claims("toolu_3", "lantern:3(1)(a)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
    assertThat(toolResult(1).get("error").get("code").asString()).isEqualTo("AGL-REG-0108");
  }

  @ParameterizedTest
  @CsvSource({"lantern:99", "Article 3", "lantern:3(1)"})
  void shouldEndWithAnInvalidAnswerWhenTheRepairedCitationIsInventedToo(String citation) {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(1)(a)"),
        claims("toolu_2", citation),
        claims("toolu_3", citation));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response)
        .isEqualTo(ended(response.runId(), RunOutcome.INVALID_ANSWER, "AGL-REG-0001"));
    assertThat(anthropic.messageRequests()).hasSize(3);
    assertThat(toolResult(2).get("error").get("code").asString()).isEqualTo("AGL-REG-0108");
  }

  @Test
  void shouldNameTheMissingPartAndTheOutsideAct() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(2)"),
        notFound("toolu_2", "the rules on interest", "Regulation (EU) 2023/1114"));

    // when
    var response = ask("May a keeper that accepts e-money tokens pay interest?");

    // then
    assertThat(response)
        .isEqualTo(
            ended(response.runId(), RunOutcome.NOT_FOUND, "AGL-REG-0005").toBuilder()
                .missingPart("the rules on interest")
                .outsideAct("Regulation (EU) 2023/1114")
                .build());
  }

  @Test
  void shouldAskAgainForAnOutsideActThatNoTextNames() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(2)"),
        notFound("toolu_2", "the rules on bells", "Directive (EU) 2015/2366"),
        notFound("toolu_3", "the rules on bells"));

    // when
    var response = ask("What are the rules on bells?");

    // then
    assertThat(response)
        .isEqualTo(
            ended(response.runId(), RunOutcome.NOT_FOUND, "AGL-REG-0005").toBuilder()
                .missingPart("the rules on bells")
                .build());
    assertThat(toolResult(2).get("error").get("code").asString()).isEqualTo("AGL-REG-0108");
  }

  @Test
  void shouldRemindTheModelOnceToGiveAFinalAnswer() {
    // given
    anthropic.stubConversation(endTurn("I do not know."), notFound("toolu_1", "the colour"));

    // when
    var response = ask("Which colour does a lantern have?");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "read_provision|{\"address\":\"lantern:99\"}|AGL-REG-0102",
        "read_provision|{\"address\":\"Article 3\"}|AGL-REG-0101",
        "read_provision|{}|AGL-REG-0101",
        "read_provision|{\"address\":\"lantern:3\\u0000(1)\"}|AGL-REG-0101",
        "read_provision|{\"address\":\"lantern:3(1)\",\"part\":2}|AGL-REG-0101",
        "read_provision|{\"address\":\"lantern:3(1)\",\"part\":0}|AGL-REG-0101",
        "search_provisions|{\"words\":\" \"}|AGL-REG-0101",
        "search_provisions|{}|AGL-REG-0101",
        "search_provisions|{\"words\":\"oil\\u0000lamp\"}|AGL-REG-0101",
        "read_annex|{}|AGL-REG-0106"
      })
  void shouldTellTheModelWhatWasWrongWithACall(String tool, String arguments, String code) {
    // given
    anthropic.stubConversation(
        toolUse("toolu_1", tool, arguments), notFound("toolu_2", "the rest"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(toolResult(1).get("error").get("code").asString()).isEqualTo(code);
  }

  @Test
  void shouldTellTheModelThatItsSearchIsTooLong() {
    // given
    anthropic.stubConversation(
        searchFor("toolu_1", "각 ".repeat(200)), notFound("toolu_2", "the rest"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(toolResult(1).get("error").get("code").asString()).isEqualTo("AGL-REG-0101");
  }
}
