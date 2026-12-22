package com.agentlab.regulation.test.recording;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.CLAIM;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.inOneReply;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.writtenClaims;
import static com.agentlab.regulation.test.fixtures.RecordingTestFixtures.answered;
import static com.agentlab.regulation.test.fixtures.RecordingTestFixtures.withReplies;
import static com.agentlab.regulation.test.recording.RecordedScenario.DIRECT_ANSWER;
import static com.agentlab.regulation.test.recording.RecordedScenario.ONE_SEARCH_DIRECT_ANSWER;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RecordedRunTest {

  @Test
  void shouldTakeTheClaimsFromTheFinalAnswerWhenProseStandsBesideIt() {
    // given
    var run =
        withReplies(
            answered(DIRECT_ANSWER, "lantern:3(1)(a)"),
            inOneReply(endTurn("Here is the answer."), claims("toolu_1", "lantern:3(1)(a)")));

    // when
    var claims = run.claimsOfTheModel();

    // then
    assertThat(claims).containsExactly(CLAIM);
  }

  @Test
  void shouldTakeTheClaimsFromTheTextOfAWrittenAnswer() {
    // given
    var run =
        withReplies(
            answered(ONE_SEARCH_DIRECT_ANSWER, "lantern:3(1)(a)"),
            writtenClaims("lantern:3(1)(a)"));

    // when
    var claims = run.claimsOfTheModel();

    // then
    assertThat(claims).containsExactly(CLAIM);
  }
}
