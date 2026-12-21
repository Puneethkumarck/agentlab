package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.written;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "newsdesk.variants.chain.timeout=1800ms")
class ResumeBusinessTest extends BusinessTest {

  private static final String REQUEST = "{\"date\":\"2026-02-10\"}";
  private static final String FRESH = "{\"date\":\"2026-02-10\",\"fresh\":true}";
  private static final String SELECTION = endTurn(selected(3));
  private static final String GROUPING = endTurn(grouped(storyWith(3)));
  private static final String WRITING = endTurn(written(1));

  ResumeBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAskOnlyForTheLastStageAfterATimeout() {
    // given
    anthropic.stubSlowConversation(Duration.ofSeconds(1), SELECTION, GROUPING);
    var timedOut = send(REQUEST).run();
    resetModel();
    anthropic.stubConversation(WRITING);

    // when
    var resumed = send(REQUEST).run();

    // then
    assertThat(timedOut.outcome()).isEqualTo(RunOutcome.TIMEOUT);
    assertThat(resumed.outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(resumed.resumedFrom()).isEqualTo(timedOut.runId());
    assertThat(anthropic.messageHeaders("X-Stage")).containsExactly("write");
  }

  @Test
  void shouldNotAskForTheFirstStageAgainAfterAnOutage() {
    // given
    var stopped = outageAfterTheFirstStage();
    anthropic.stubConversation(GROUPING, WRITING);

    // when
    var resumed = send(REQUEST).run();

    // then
    assertThat(resumed.outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(resumed.resumedFrom()).isEqualTo(stopped);
    assertThat(anthropic.messageHeaders("X-Stage")).containsExactly("group", "write");
  }

  @Test
  void shouldResumeACrashedRunOnceItsLeaseIsOver() {
    // given
    var crashed = outageAfterTheFirstStage();
    leaseUntil("1 hour");
    var whileHeld = send(REQUEST);
    leaseUntil("-1 second");
    anthropic.stubConversation(GROUPING, WRITING);

    // when
    var resumed = send(REQUEST).run();

    // then
    assertThat(whileHeld.status()).isEqualTo(409);
    assertThat(resumed.resumedFrom()).isEqualTo(crashed);
  }

  @ParameterizedTest
  @ValueSource(strings = {REQUEST, FRESH})
  void shouldRefuseTheSameRequestWhileARunHoldsIt(String request) {
    // given
    outageAfterTheFirstStage();
    leaseUntil("1 hour");

    // when
    var reply = send(request);

    // then
    assertThat(reply.status()).isEqualTo(409);
    assertThat(reply.error().code()).isEqualTo("AGL-NWS-0204");
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldRunWholeWhenFresh() {
    // given
    outageAfterTheFirstStage();
    anthropic.stubConversation(SELECTION, GROUPING, WRITING);

    // when
    var fresh = send(FRESH).run();

    // then
    assertThat(fresh.outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(fresh.resumedFrom()).isNull();
    assertThat(anthropic.messageRequests()).hasSize(3);
  }

  @Test
  void shouldRunWholeAgainAfterAnAnswer() {
    // given
    anthropic.stubConversation(SELECTION, GROUPING, WRITING, SELECTION, GROUPING, WRITING);
    send(REQUEST);

    // when
    var again = send(REQUEST).run();

    // then
    assertThat(again.outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(again.resumedFrom()).isNull();
    assertThat(anthropic.messageRequests()).hasSize(6);
  }
}
