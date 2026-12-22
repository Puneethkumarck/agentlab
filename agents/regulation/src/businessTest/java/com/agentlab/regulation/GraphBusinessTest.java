package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.follow;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.lookUp;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.ToolResultFixtures.INTO_THE_RECORD;
import static com.agentlab.regulation.test.fixtures.ToolResultFixtures.LANTERN_DEFINED;
import static com.agentlab.regulation.test.fixtures.ToolResultFixtures.NOT_DEFINED;
import static com.agentlab.regulation.test.fixtures.ToolResultFixtures.OUT_OF_THE_PENALTIES;
import static com.agentlab.regulation.test.fixtures.ToolResultFixtures.OUT_OF_THE_TOKENS;
import static com.agentlab.regulation.test.fixtures.ToolResultFixtures.REFERS_TO_NOTHING;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.infrastructure.engine.FollowToolResult;
import com.agentlab.regulation.infrastructure.engine.TermToolResult;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class GraphBusinessTest extends BusinessTest {

  GraphBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldFollowReferencesOutOfAnArticle() {
    // given
    anthropic.stubConversation(
        follow("toolu_1", "lantern:4", "out"), claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(toolResult(1, FollowToolResult.class)).isEqualTo(OUT_OF_THE_PENALTIES);
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
  }

  @Test
  void shouldFollowReferencesIntoAPoint() {
    // given
    anthropic.stubConversation(
        follow("toolu_1", "lantern:3(1)(b)", "into"), claims("toolu_2", "lantern:4(2)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(toolResult(1, FollowToolResult.class)).isEqualTo(INTO_THE_RECORD);
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
  }

  @Test
  void shouldNameAnOutsideActThatAReferenceLeadsTo() {
    // given
    anthropic.stubConversation(
        follow("toolu_1", "lantern:3(2)", "out"),
        notFound("toolu_2", "interest", "Regulation (EU) 2023/1114"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(toolResult(1, FollowToolResult.class)).isEqualTo(OUT_OF_THE_TOKENS);
    assertThat(response.outsideAct()).isEqualTo("Regulation (EU) 2023/1114");
  }

  @Test
  void shouldSayWhenAProvisionRefersToNothing() {
    // given
    anthropic.stubConversation(
        follow("toolu_1", "lantern:1", "out"), notFound("toolu_2", "the rest"));

    // when
    ask(QUESTION);

    // then
    assertThat(toolResult(1, FollowToolResult.class)).isEqualTo(REFERS_TO_NOTHING);
  }

  @Test
  void shouldLookUpADefinedTermThatCanBeCited() {
    // given
    anthropic.stubConversation(
        lookUp("toolu_1", "Paper lanterns"), claims("toolu_2", "lantern:2(1)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(toolResult(1, TermToolResult.class)).isEqualTo(LANTERN_DEFINED);
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
  }

  @Test
  void shouldNameSimilarTermsWhenNoneIsDefined() {
    // given
    anthropic.stubConversation(lookUp("toolu_1", "lantern"), notFound("toolu_2", "the meaning"));

    // when
    ask(QUESTION);

    // then
    assertThat(toolResult(1, TermToolResult.class)).isEqualTo(NOT_DEFINED);
  }

  @ParameterizedTest
  @CsvSource({
    "lantern:3, sideways, AGL-REG-0101",
    "Article 3, out, AGL-REG-0101",
    "lantern:99, out, AGL-REG-0102",
  })
  void shouldTellTheModelWhatToCorrect(String address, String direction, String code) {
    // given
    anthropic.stubConversation(
        follow("toolu_1", address, direction), notFound("toolu_2", "the rest"));

    // when
    ask(QUESTION);

    // then
    assertThat(toolResult(1).get("error").get("code").asString()).isEqualTo(code);
  }

  @Test
  void shouldOfferEveryLookupByDefault() {
    // given
    anthropic.stubConversation(notFound("toolu_1", "all of it"));

    // when
    ask(QUESTION);

    // then
    var request = anthropic.messageRequests().getFirst();
    assertThat(request.get("tools").valueStream().map(tool -> tool.get("name").asString()))
        .containsExactly(
            "final_answer",
            "follow_references",
            "look_up_term",
            "read_provision",
            "search_provisions");
    assertThat(request.get("system").toString()).contains("follow_references", "look_up_term");
  }
}
