package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.TEST_CITED;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.answered;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.ended;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.inOneReply;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {"regulation.run.max-steps=2", "regulation.run.token-budget=1000"})
class RunLimitsBusinessTest extends BusinessTest {

  RunLimitsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldStopAtTheStepLimit() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:1"), read("toolu_2", "lantern:2"), read("toolu_3", "lantern:3"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(ended(response.runId(), RunOutcome.STEP_LIMIT, "AGL-REG-0006"));
    assertThat(anthropic.messageRequests()).hasSize(2);
  }

  @Test
  void shouldKeepAValidAnswerGivenInTheLastStep() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(1)(a)"),
        inOneReply(claims("toolu_2", "lantern:3(1)(a)"), read("toolu_3", "lantern:1")));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
    assertThat(anthropic.messageRequests()).hasSize(2);
  }

  @Test
  void shouldStopWhenTheTokensAreUsedUp() {
    // given
    anthropic.stubConversation(
        withUsage(read("toolu_1", "lantern:1"), 900, 200), read("toolu_2", "lantern:2"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response)
        .isEqualTo(ended(response.runId(), RunOutcome.BUDGET_EXHAUSTED, "AGL-REG-0007"));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldStopWhenTheModelRepeatsItsCall() {
    // given
    anthropic.stubConversation(read("toolu_1", "lantern:1"), read("toolu_2", "lantern:1"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(ended(response.runId(), RunOutcome.STAGNATED, "AGL-REG-0009"));
  }
}
