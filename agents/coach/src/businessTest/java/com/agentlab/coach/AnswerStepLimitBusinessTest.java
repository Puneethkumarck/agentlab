package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.AnswerFixtures.made;
import static com.agentlab.coach.test.fixtures.AnswerFixtures.marked;
import static com.agentlab.coach.test.fixtures.AnswerFixtures.notReviewed;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "coach.marking.run.max-steps=1")
class AnswerStepLimitBusinessTest extends BusinessTest {

  AnswerStepLimitBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldKeepTheQuestionDueWhenNoCallIsLeftForTheRepair() {
    // given
    anthropic.stubConversation(marked(made(1, "the trees")), marked(made(1, "leaves")));

    // when
    var response = coach.answer(learner, "wind-sign", 1, "The leaves.");

    // then
    assertThat(response)
        .isEqualTo(notReviewed(response.runId(), RunOutcome.STEP_LIMIT, "AGL-COA-0006"));
    assertThat(coach.nextQuestion(learner).question().asking()).isEqualTo(1);
  }
}
