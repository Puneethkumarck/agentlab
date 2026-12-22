package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.AnswerFixtures.made;
import static com.agentlab.coach.test.fixtures.AnswerFixtures.marked;
import static com.agentlab.coach.test.fixtures.AnswerFixtures.notReviewed;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {"coach.marking.run.token-budget=1000", "coach.marking.run.timeout=2s"})
class AnswerLimitsBusinessTest extends BusinessTest {

  AnswerLimitsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldKeepTheQuestionDueWhenTheTokensAreUsedUp() {
    // given
    anthropic.stubConversation(
        withUsage(marked(made(1, "the trees")), 900, 200), marked(made(1, "leaves")));

    // when
    var response = coach.answer(learner, "wind-sign", 1, "The leaves.");

    // then
    assertThat(response)
        .isEqualTo(notReviewed(response.runId(), RunOutcome.BUDGET_EXHAUSTED, "AGL-COA-0007"));
    assertThat(coach.nextQuestion(learner).question().asking()).isEqualTo(1);
  }

  @Test
  void shouldKeepTheQuestionDueWhenTheModelTakesTooLong() {
    // given
    anthropic.stubSlowConversation(Duration.ofSeconds(3), marked(made(1, "leaves")));

    // when
    var response = coach.answer(learner, "wind-sign", 1, "The leaves.");

    // then
    assertThat(response)
        .isEqualTo(notReviewed(response.runId(), RunOutcome.TIMEOUT, "AGL-COA-0008"));
    assertThat(coach.nextQuestion(learner).question().asking()).isEqualTo(1);
  }
}
