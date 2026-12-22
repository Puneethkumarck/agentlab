package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.TEST_CITED;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.answered;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.ended;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.test.fixtures.QuestionFixtures;

import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(
    properties = {
      "regulation.variant=langgraph",
      "regulation.run.max-steps=30",
      "regulation.run.token-budget=1000000"
    })
class LangGraphLongRunBusinessTest extends BusinessTest {

  LangGraphLongRunBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerInTheLastStepOfALongRun() {
    // given
    var lookups =
        IntStream.range(0, 29)
            .mapToObj(
                turn -> read("toolu_" + turn, turn % 2 == 0 ? "lantern:1" : "lantern:3(1)(a)"));
    anthropic.stubConversation(
        Stream.concat(lookups, Stream.of(claims("toolu_last", "lantern:3(1)(a)")))
            .toArray(String[]::new));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
    assertThat(anthropic.messageRequests()).hasSize(30);
  }

  @Test
  void shouldNotLogANameThatTheModelMadeUp(CapturedOutput output) {
    // given
    var calls =
        IntStream.range(0, 41)
            .mapToObj(turn -> toolUse("toolu_" + turn, "osprey_77", "{\"turn\":" + turn + "}"))
            .reduce(QuestionFixtures::inOneReply)
            .orElseThrow();
    anthropic.stubConversation(calls);

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response)
        .isEqualTo(ended(response.runId(), RunOutcome.INVALID_ANSWER, "AGL-REG-0001"));
    assertThat(output.getOut())
        .contains("too many calls of one tool, limit 40")
        .doesNotContain("osprey_77");
  }

  @Test
  void shouldEndALongRunAtItsOwnLimit() {
    // given
    anthropic.stubConversation(
        IntStream.range(0, 31)
            .mapToObj(turn -> read("toolu_" + turn, turn % 2 == 0 ? "lantern:1" : "lantern:2"))
            .toArray(String[]::new));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(ended(response.runId(), RunOutcome.STEP_LIMIT, "AGL-REG-0006"));
    assertThat(anthropic.messageRequests()).hasSize(30);
  }
}
