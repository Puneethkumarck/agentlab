package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.ended;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.writtenClaims;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {"regulation.variant=one-search", "regulation.run.timeout=1s"})
class OneSearchTimeoutBusinessTest extends BusinessTest {

  OneSearchTimeoutBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldGiveNoAnswerThatComesTooLate() {
    // given
    anthropic.stubSlowConversation(Duration.ofMillis(1_500), writtenClaims("lantern:3(1)(a)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(ended(response.runId(), RunOutcome.TIMEOUT, "AGL-REG-0008"));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }
}
