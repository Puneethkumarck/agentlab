package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.reply;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesCiting;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.story;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.api.model.DigestRunResponse;
import com.agentlab.platform.run.RunOutcome;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {"newsdesk.variants.baseline.max-steps=1", "newsdesk.variants.chain.max-steps=2"})
class RunStopsBusinessTest extends BusinessTest {

  RunStopsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  static Stream<Arguments> stoppingReplies() {
    return Stream.of(
        arguments(endTurn(reply(0, storiesCiting(99, 99))), RunOutcome.STEP_LIMIT, "AGL-NWS-0006"),
        arguments(
            withUsage(endTurn(reply(0, storiesCiting(1, 1))), 43_000, 1_001),
            RunOutcome.BUDGET_EXHAUSTED,
            "AGL-NWS-0007"),
        arguments(
            endTurn(reply(0, story("Write to press@corvid.example.", 1))),
            RunOutcome.GUARD_TRIPPED,
            "AGL-NWS-0010"),
        arguments(refusal(), RunOutcome.MODEL_REFUSED, "AGL-NWS-0011"));
  }

  @ParameterizedTest
  @MethodSource("stoppingReplies")
  void shouldEndWithItsOutcomeAndNoDigest(String reply, RunOutcome outcome, String code) {
    // given
    anthropic.stubConversation(reply);

    // when
    var response = baselineOf("2026-02-10");

    // then
    assertThat(response)
        .isEqualTo(
            new DigestRunResponse(
                outcome, code, response.runId(), null, false, null, null, null, null));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldAnswerJustUnderTheDaysTokenBudget() {
    // given
    anthropic.stubConversation(withUsage(endTurn(reply(0, storiesCiting(1, 1))), 43_000, 999));

    // when
    var response = baselineOf("2026-02-10");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
  }

  @Test
  void shouldStopAChainWhoseRepairUsedUpTheStepCap() {
    // given
    anthropic.stubConversation(endTurn(selected(99)), endTurn(selected(3)));

    // when
    var response = digestOf("2026-02-10");

    // then
    assertThat(response)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.STEP_LIMIT,
                "AGL-NWS-0006",
                response.runId(),
                null,
                false,
                null,
                null,
                null,
                null));
    assertThat(anthropic.messageRequests()).hasSize(2);
  }

  @Test
  void shouldStopAChainWhoseStagesTogetherCrossTheDaysTokenBudget() {
    // given
    anthropic.stubConversation(
        withUsage(endTurn(selected(3)), 50_000, 0),
        withUsage(endTurn(grouped(storyWith(3))), 42_000, 1));

    // when
    var response = digestOf("2026-02-10");

    // then
    assertThat(response)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.BUDGET_EXHAUSTED,
                "AGL-NWS-0007",
                response.runId(),
                null,
                false,
                null,
                null,
                null,
                null));
    assertThat(anthropic.messageRequests()).hasSize(2);
  }
}
