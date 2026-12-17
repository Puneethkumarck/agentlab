package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.ResearchResponse;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "research.run.timeout=1s")
class RunTimeoutBusinessTest extends BusinessTest {

  RunTimeoutBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldStopWhenModelReplyOutlastsTimeout() {
    // given
    anthropic.stubSlowConversation(
        Duration.ofMillis(1_500),
        toolUse("toolu_1", "wiki_search", "{\"query\":\"Lisbon Oceanarium\"}"));

    // when
    var response =
        client
            .post()
            .uri("/v1/questions")
            .body(new AskQuestionRequest("When was the Lisbon Oceanarium opened?"))
            .retrieve()
            .body(ResearchResponse.class);

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new ResearchResponse(RunOutcome.TIMEOUT, "AGL-RES-0008", response.runId(), null, null));
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(wikipedia.searchRequestCount("Lisbon Oceanarium")).isZero();
  }
}
