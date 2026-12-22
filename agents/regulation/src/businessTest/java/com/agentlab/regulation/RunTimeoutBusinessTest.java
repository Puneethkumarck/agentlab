package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.ended;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "regulation.run.timeout=1s")
class RunTimeoutBusinessTest extends BusinessTest {

  RunTimeoutBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldStopWhenTheTimeIsUp() {
    // given
    anthropic.stubSlowConversation(Duration.ofMillis(1_500), read("toolu_1", "lantern:1"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(ended(response.runId(), RunOutcome.TIMEOUT, "AGL-REG-0008"));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }
}
