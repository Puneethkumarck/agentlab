package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.withCacheUsage;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.wikiSearch;
import static com.agentlab.research.test.stubs.wikipedia.WikipediaStubs.hit;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.ResearchResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = {"research.run.max-steps=3", "research.run.token-budget=1000"})
class RunLimitsBusinessTest extends BusinessTest {

  private static final String QUESTION = "When was the Lisbon Oceanarium opened?";

  RunLimitsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldStopAtStepLimitAfterThreeSteps(CapturedOutput output) {
    // given
    wikipedia.stubSearch("Lisbon", hit("Lisbon", "capital of Portugal"));
    wikipedia.stubSearch("Lisbon Oceanarium", hit("Lisbon Oceanarium", "an aquarium"));
    wikipedia.stubSearch("Lisboa Oceanario", hit("Lisbon Oceanarium", "an aquarium"));
    anthropic.stubConversation(
        wikiSearch("toolu_1", "Lisbon"),
        wikiSearch("toolu_2", "Lisbon Oceanarium"),
        wikiSearch("toolu_3", "Lisboa Oceanario"),
        wikiSearch("toolu_4", "never sent"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.STEP_LIMIT, "AGL-RES-0006", response.runId(), null, null));
    assertThat(anthropic.messageRequests()).hasSize(3);
    assertThat(output.getOut())
        .containsOnlyOnce(
            "{\"event\":\"run_stopped\",\"runId\":\""
                + response.runId()
                + "\",\"outcome\":\"STEP_LIMIT\",\"steps\":3,");
  }

  @Test
  void shouldCountCachedTokensInTokenBudget() {
    // given
    anthropic.stubConversation(
        withCacheUsage(wikiSearch("toolu_1", "Lisbon Oceanarium"), 800, 200));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.BUDGET_EXHAUSTED, "AGL-RES-0007", response.runId(), null, null));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldStopWhenReplyExhaustsTokenBudgetWithoutRunningItsTool() {
    // given
    anthropic.stubConversation(withUsage(wikiSearch("toolu_1", "Lisbon Oceanarium"), 900, 200));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.BUDGET_EXHAUSTED, "AGL-RES-0007", response.runId(), null, null));
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(wikipedia.searchRequestCount("Lisbon Oceanarium")).isZero();
  }

  @Test
  void shouldStopStagnatedRunAfterSameCallTwice() {
    // given
    wikipedia.stubSearch("Lisbon Oceanarium", hit("Lisbon Oceanarium", "an aquarium"));
    anthropic.stubConversation(
        wikiSearch("toolu_1", "Lisbon Oceanarium"), wikiSearch("toolu_2", "Lisbon Oceanarium"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(
                RunOutcome.STAGNATED, "AGL-RES-0009", response.runId(), null, null));
    assertThat(anthropic.messageRequests()).hasSize(2);
    assertThat(wikipedia.searchRequestCount("Lisbon Oceanarium")).isOne();
  }
}
