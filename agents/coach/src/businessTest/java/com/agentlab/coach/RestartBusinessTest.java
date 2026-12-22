package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.ReplyFixtures.ASK_WIND;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.WIND_REPLY;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.answered;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.messagesOf;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.read;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.test.config.StartedCoach;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RestartBusinessTest {

  private final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());

  @BeforeEach
  void forgetEarlierModelCalls() {
    SharedWireMock.server().resetAll();
  }

  @Test
  void shouldGoOnWithASessionAfterARestart() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "wind"),
        reply("toolu_2", WIND_REPLY, "wind"),
        reply("toolu_3", "The leaves, as I said.", "wind"));
    var database = SharedPostgres.newDatabase();
    try (var before = StartedCoach.start(database);
        var after = StartedCoach.start(database)) {
      var session = before.client().open("ada");
      before.client().send(session, ASK_WIND);
      before.close();

      // when
      var second = after.client().send(session, "What was the sign?");

      // then
      assertThat(second).isEqualTo(answered(second.runId(), "The leaves, as I said.", "wind"));
      assertThat(messagesOf(after.client().read(session)))
          .containsExactly(ASK_WIND, "What was the sign?");
    }
  }
}
