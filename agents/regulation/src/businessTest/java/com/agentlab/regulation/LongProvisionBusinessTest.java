package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.follow;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.readPart;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.searchFor;
import static com.agentlab.regulation.test.fixtures.ToolResultFixtures.DUTIES_FIRST_PART;
import static com.agentlab.regulation.test.fixtures.ToolResultFixtures.DUTIES_SECOND_PART;
import static com.agentlab.regulation.test.fixtures.ToolResultFixtures.DUTIES_SHORTENED;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.infrastructure.engine.FollowToolResult;
import com.agentlab.regulation.infrastructure.engine.FollowToolResult.FollowedResult;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult;
import com.agentlab.regulation.infrastructure.engine.SearchToolResult;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {"regulation.tools.result-max-chars=110", "regulation.tools.shortened-chars=20"})
class LongProvisionBusinessTest extends BusinessTest {

  LongProvisionBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldNameTheOtherPartsAndCountAllOfThemAsTheWhole() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(1)"),
        readPart("toolu_2", "lantern:3(1)", 2),
        claims("toolu_3", "lantern:3(1)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(toolResult(1, ReadToolResult.class)).isEqualTo(DUTIES_FIRST_PART);
    assertThat(toolResult(2, ReadToolResult.class)).isEqualTo(DUTIES_SECOND_PART);
  }

  @Test
  void shouldNotTakeAShortenedResultAsGiven() {
    // given
    anthropic.stubConversation(
        searchFor("toolu_1", "record of the test"),
        claims("toolu_2", "lantern:3(1)"),
        claims("toolu_3", "lantern:3(1)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.INVALID_ANSWER);
    var shown = toolResult(1, SearchToolResult.class);
    assertThat(shown.results()).contains(DUTIES_SHORTENED);
    assertThat(shown.note())
        .isEqualTo(
            "A shortened text is only a lead. Read the provision with read_provision before you cite"
                + " it.");
  }

  @Test
  void shouldNotTakeAShortenedResultOfAReferenceAsGiven() {
    // given
    anthropic.stubConversation(
        follow("toolu_1", "lantern:4", "out"),
        claims("toolu_2", "lantern:3(1)(b)"),
        claims("toolu_3", "lantern:3(1)(b)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.INVALID_ANSWER);
    assertThat(toolResult(1, FollowToolResult.class).results())
        .extracting(FollowedResult::shortened)
        .containsExactly(false, true);
  }
}
