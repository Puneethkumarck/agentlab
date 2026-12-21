package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.reply;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesCiting;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.api.model.DigestRunResponse;
import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "newsdesk.variants.baseline.timeout=1s")
class RunTimeoutBusinessTest extends BusinessTest {

  RunTimeoutBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldStopWhenTheReplyOutlastsTheTimeout() {
    // given
    anthropic.stubSlowConversation(
        Duration.ofMillis(1_500), endTurn(reply(0, storiesCiting(1, 1))));

    // when
    var response = baselineOf("2026-02-10");

    // then
    assertThat(response)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.TIMEOUT,
                "AGL-NWS-0008",
                response.runId(),
                null,
                false,
                null,
                null,
                null,
                null));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }
}
