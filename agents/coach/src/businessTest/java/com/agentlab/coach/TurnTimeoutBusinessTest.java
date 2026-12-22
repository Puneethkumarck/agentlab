package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.ReplyFixtures.ASK_WIND;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.ended;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.read;
import static org.assertj.core.api.Assertions.assertThat;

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
  void shouldStopWhenTheTimeIsUpAndStoreNothing() {
    // given
    anthropic.stubSlowConversation(Duration.ofMillis(1_500), read("toolu_1", "wind"));
    var session = coach.open(learner);

    // when
    var response = coach.send(session, ASK_WIND);

    // then
    assertThat(response).isEqualTo(ended(response.runId(), RunOutcome.TIMEOUT, "AGL-COA-0008"));
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(coach.read(session)).isEqualTo(session);
  }
}
