package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.ReplyFixtures.answered;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.ended;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.summary;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.textOf;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.stage.StageHeaders;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {
      "coach.turn.compaction.above-tokens=1000",
      "coach.turn.compaction.turns-kept=1",
      "coach.turn.run.max-steps=2"
    })
class LongSessionLimitsBusinessTest extends BusinessTest {

  private static final String ARTICLE = "Kites need a steady wind. ".repeat(200);

  private SessionResponse session;

  LongSessionLimitsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void aSessionWithASummaryAndALongSecondTurn() {
    anthropic.stubConversation(
        reply("toolu_1", "Reply 1."),
        reply("toolu_2", "Reply 2."),
        summary("First summary."),
        reply("toolu_3", "Reply 3."),
        reply("toolu_4", "Reply 4."));
    session = coach.open(learner);
    coach.send(session, "Message 1.", ARTICLE);
    coach.sendMessages(session, 2, 3);
    coach.send(session, "Message 4.", ARTICLE);
    forgetEarlierModelCalls();
  }

  @Test
  void shouldLeaveTheMaterialOutOfASecondSummaryAndKeepAsManyTurnsAsSet() {
    // given
    anthropic.stubConversation(
        summary("Second summary."),
        reply("toolu_5", "Reply 5."),
        summary("Third summary."),
        reply("toolu_6", "Reply 6."));
    coach.send(session, "Message 5.");

    // when
    coach.send(session, "Message 6.");

    // then
    var requests = anthropic.messageRequests();
    assertThat(anthropic.messageHeaders(StageHeaders.INPUT))
        .containsExactly("turns=2,3", null, "turns=4", null);
    assertThat(textOf(requests.get(2)))
        .contains("Second summary.", "Message 4.")
        .doesNotContain("Message 5.", "steady wind");
    assertThat(textOf(requests.getLast()))
        .contains("Third summary.", "Message 5.")
        .doesNotContain("Message 4.");
  }

  @Test
  void shouldKeepTheEarlierSummaryWhenTheNextOneFails() {
    // given
    anthropic.stubConversation(refusal(), reply("toolu_5", "Reply 5."));

    // when
    var response = coach.send(session, "Message 5.");

    // then
    assertThat(response).isEqualTo(answered(response.runId(), "Reply 5."));
    assertThat(textOf(anthropic.messageRequests().getLast()))
        .contains("First summary.", "Message 2.", "Message 3.", "Message 4.")
        .doesNotContain("Message 1.");
  }

  @Test
  void shouldEndTheTurnAtItsLimitWhenTheFailedSummaryUsedItUp() {
    // given
    anthropic.stubConversation(summary(" "), summary(" "));

    // when
    var response = coach.send(session, "Message 5.");

    // then
    assertThat(response).isEqualTo(ended(response.runId(), RunOutcome.STEP_LIMIT, "AGL-COA-0006"));
    assertThat(anthropic.messageRequests()).hasSize(2);
    assertThat(coach.read(session).turns()).hasSize(4);
  }
}
