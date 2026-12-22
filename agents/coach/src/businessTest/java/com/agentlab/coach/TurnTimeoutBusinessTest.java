package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.ReplyFixtures.ASK_WIND;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.ended;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.read;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.SessionResponse.StoredTurnResponse;
import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "coach.turn.run.timeout=1s")
class TurnTimeoutBusinessTest extends BusinessTest {

  TurnTimeoutBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldStoreNothingWhenTheTimeIsUpAndTakeTheMessageAgain() {
    // given
    var session = coach.open(learner);
    anthropic.stubSlowConversation(Duration.ofMillis(1_500), read("toolu_1", "wind"));
    var late = coach.send(session, ASK_WIND);
    var callsOfTheLateRun = anthropic.messageRequests();
    forgetEarlierModelCalls();
    anthropic.stubConversation(reply("toolu_1", "Hello."));

    // when
    var again = coach.send(session, ASK_WIND);

    // then
    assertThat(late).isEqualTo(ended(late.runId(), RunOutcome.TIMEOUT, "AGL-COA-0008"));
    assertThat(callsOfTheLateRun).hasSize(1);
    assertThat(coach.read(session).turns())
        .singleElement()
        .returns(again.runId(), StoredTurnResponse::runId);
  }
}
