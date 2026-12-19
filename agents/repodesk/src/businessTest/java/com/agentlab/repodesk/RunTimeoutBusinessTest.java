package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = "repodesk.run.timeout=1s")
class RunTimeoutBusinessTest extends SlackBusinessTest {

  @Test
  void shouldAskForASmallerQuestionWhenTheTimeIsUp(CapturedOutput output) {
    // given
    anthropic.stubSlowConversation(Duration.ofMillis(1_500), readsFile("README.md"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(LIMIT_REACHED);
    assertThat(gitHub.calls()).isEmpty();
    assertThat(output.getAll()).contains("AGL-RPD-0008");
  }
}
