package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.MemoryFixtures.EVENINGS;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.EVENINGS_SAID;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.proposed;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.proposing;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.refusing;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.answered;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.TurnResponse.RefusedMemoryResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = "coach.turn.run.max-steps=1")
class MemoryCheckLimitsBusinessTest extends BusinessTest {

  MemoryCheckLimitsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerAndStoreNothingWhenTheReplyUsedTheLastModelCall(CapturedOutput output) {
    // given
    anthropic.stubConversation(
        proposing("toolu_1", "Noted.", proposed("fact", EVENINGS, EVENINGS_SAID)));
    var session = coach.open(learner);

    // when
    var turn = coach.send(session, EVENINGS_SAID);

    // then
    assertThat(turn)
        .isEqualTo(
            refusing(
                answered(turn.runId(), "Noted."),
                new RefusedMemoryResponse("FACT", EVENINGS, "NOT_CHECKED")));
    assertThat(coach.memories(learner)).isEmpty();
    assertThat(coach.read(session).turns()).hasSize(1);
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(output.getOut())
        .containsPattern(
            "\"event\":\"run_stopped\",\"runId\":\"%s\",\"outcome\":\"STEP_LIMIT\""
                .formatted(turn.runId()));
  }
}
