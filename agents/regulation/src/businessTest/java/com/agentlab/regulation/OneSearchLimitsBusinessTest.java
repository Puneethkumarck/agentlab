package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.ended;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.writtenClaims;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {
      "regulation.variant=one-search",
      "regulation.run.timeout=1s",
      "regulation.run.token-budget=1000"
    })
class OneSearchLimitsBusinessTest extends BusinessTest {

  OneSearchLimitsBusinessTest(@LocalServerPort int port) {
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

  @Test
  void shouldNotAskAgainWhenTheTokensAreUsedUp() {
    // given
    anthropic.stubConversation(
        withUsage(writtenClaims("lantern:9"), 900, 200), writtenClaims("lantern:3(1)(a)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response)
        .isEqualTo(ended(response.runId(), RunOutcome.BUDGET_EXHAUSTED, "AGL-REG-0007"));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }
}
