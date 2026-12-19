package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.reply;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesCiting;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class ModelFailureBusinessTest extends BusinessTest {

  ModelFailureBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerServiceUnavailableWithTheRunIdWhenBothModelsAreDown() {
    // given
    anthropic.stubFailure(503);

    // when
    var reply = send("{\"date\":\"2026-02-10\"}");

    // then
    assertThat(reply.status()).isEqualTo(503);
    assertThat(reply.error().code()).isEqualTo("AGL-NWS-0002");
    assertThat(reply.error().details().errors().get("runId"))
        .singleElement()
        .asString()
        .isNotBlank();
    assertThat(anthropic.messageRequestsFor(FALLBACK)).isNotEmpty();
  }

  @Test
  void shouldHideARejectedRequestAndNotRetryIt() {
    // given
    anthropic.stubFailure(400);

    // when
    var reply = send("{\"date\":\"2026-02-10\"}");

    // then
    assertThat(reply.status()).isEqualTo(500);
    assertThat(reply.error().code()).isEqualTo("AGL-NWS-0004");
    assertThat(reply.error().message()).isEqualTo("Internal Server Error");
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldAnswerFromTheFallbackModel() {
    // given
    anthropic.stubFailureFor(PRIMARY, 529);
    anthropic.stubConversationFor(FALLBACK, endTurn(reply(0, storiesCiting(1, 1))));

    // when
    var response = baselineOf("2026-02-10");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(anthropic.messageRequestsFor(FALLBACK)).hasSize(1);
  }
}
