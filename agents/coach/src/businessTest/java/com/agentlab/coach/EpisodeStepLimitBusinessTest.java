package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.EpisodeFixtures.GUSTS;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.TREES;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episodeReply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = "coach.episode.run.max-steps=1")
class EpisodeStepLimitBusinessTest extends BusinessTest {

  EpisodeStepLimitBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldCloseTheSessionWhenNoCallIsLeftForTheRepair(CapturedOutput output) {
    // given
    anthropic.stubConversation(reply("toolu_1", "Hello."));
    var session = coach.open(learner);
    coach.send(session, "Hello.");
    forgetEarlierModelCalls();
    anthropic.stubConversation(
        episodeReply(GUSTS, TREES, "sail"), episodeReply(GUSTS, TREES, "wind"));

    // when
    var closed = coach.close(session);

    // then
    assertThat(closed.closedAt()).isNotNull();
    assertThat(output.getOut())
        .contains("wrote no episode of the session " + session.id() + ": STEP_LIMIT");
  }
}
