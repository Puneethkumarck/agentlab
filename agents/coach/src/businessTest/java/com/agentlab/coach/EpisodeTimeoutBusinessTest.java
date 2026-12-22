package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.EpisodeFixtures.GUSTS;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.TREES;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episodeReply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = "coach.episode.run.timeout=2s")
class EpisodeTimeoutBusinessTest extends BusinessTest {

  EpisodeTimeoutBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldCloseTheSessionWhenTheModelTakesTooLong(CapturedOutput output) {
    // given
    anthropic.stubConversation(reply("toolu_1", "Hello."));
    var session = coach.open(learner);
    coach.send(session, "Hello.");
    forgetEarlierModelCalls();
    anthropic.stubSlowConversation(Duration.ofSeconds(3), episodeReply(GUSTS, TREES, "wind"));

    // when
    var closed = coach.close(session);

    // then
    assertThat(closed.closedAt()).isNotNull();
    assertThat(output.getOut())
        .contains("wrote no episode of the session " + session.id() + ": TIMEOUT");
  }
}
