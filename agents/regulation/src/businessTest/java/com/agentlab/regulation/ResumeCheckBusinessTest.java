package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.withThinking;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.searchFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.config.ScriptedModel;
import com.agentlab.regulation.test.eval.ResumeCheck;

import java.math.BigDecimal;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ResumeCheckBusinessTest {

  private static final Path MADE_UP = Path.of("src/businessTest/resources/evals-of-the-lantern");
  private static final Path CORPUS = Path.of("src/testFixtures/corpus");
  private static final String OPUS = "claude-opus-5-5";
  private static final String SONNET = "claude-sonnet-5-5";
  private static final String QUESTION = "before-sale";
  private static final String[] SCRIPTED_MODEL = ScriptedModel.settings();

  private final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());
  private final ResumeCheck check = new ResumeCheck(MADE_UP, CORPUS);

  @BeforeEach
  void forgetEarlierReplies() {
    SharedWireMock.server().resetAll();
  }

  @Test
  void shouldPassWhenTheModelAnswersWithTheRestoredReasoning() {
    // given
    anthropic.stubConversationFor(
        OPUS,
        searchFor("toolu_1", "before the sale"),
        withThinking(read("toolu_2", "lantern:3(1)(a)"), "I read it.", "c2lnLTE="),
        claims("toolu_3", "lantern:3(1)(a)"));

    // when
    var result = check.run(QUESTION, SCRIPTED_MODEL);

    // then
    assertThat(result)
        .isEqualTo(new ResumeCheck.Result(2, 1, 1, new BigDecimal("0.0024"), "lantern:3(1)(a)"));
    assertThat(anthropic.messageRequests()).hasSize(3);
    assertThat(anthropic.messageRequests().getLast().get("messages").toString())
        .contains("I read it.", "c2lnLTE=");
  }

  @Test
  void shouldAskForAnotherQuestionWhenTheModelGaveNoReasoning() {
    // given
    anthropic.stubConversationFor(
        OPUS, read("toolu_1", "lantern:3(1)(a)"), claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var thrown = catchThrowable(() -> check.run(QUESTION, SCRIPTED_MODEL));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage(
            "The model answered before-sale without reasoning before its last call: name another"
                + " question");
  }

  @Test
  void shouldFailWhenTheProviderRefusesTheRestoredReasoning() {
    // given
    anthropic.stubFailure(400);
    anthropic.stubConversationFor(
        OPUS, withThinking(read("toolu_1", "lantern:3(1)(a)"), "I read it.", "c2lnLTE="));
    anthropic.stubConversationFor(SONNET, claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var thrown = catchThrowable(() -> check.run(QUESTION, SCRIPTED_MODEL));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("The resumed run of before-sale failed: the restored reasoning is not proven")
        .hasCauseInstanceOf(RuntimeException.class);
  }

  @Test
  void shouldFailWhenOnlyTheFallbackModelAnswered() {
    // given
    anthropic.stubFailure(500);
    anthropic.stubConversationFor(
        OPUS, withThinking(read("toolu_1", "lantern:3(1)(a)"), "I read it.", "c2lnLTE="));
    anthropic.stubConversationFor(SONNET, claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var thrown = catchThrowable(() -> check.run(QUESTION, SCRIPTED_MODEL));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage(
            "The resumed run of before-sale was answered by [claude-opus-5-5, claude-sonnet-5-5],"
                + " not by claude-opus-5-5 alone");
  }

  @Test
  void shouldFailWhenTheReasoningToRestoreIsThatOfTheFallbackModel() {
    // given
    anthropic.stubFailureFor(OPUS, 500);
    anthropic.stubConversationFor(
        SONNET,
        withThinking(read("toolu_1", "lantern:3(1)(a)"), "I read it.", "c2lnLTE="),
        claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var thrown = catchThrowable(() -> check.run(QUESTION, SCRIPTED_MODEL));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage(
            "The stopped run of before-sale was answered by [claude-opus-5-5, claude-sonnet-5-5],"
                + " not by claude-opus-5-5 alone");
  }

  @Test
  void shouldFailWhenTheResumedRunEndsWithoutAnAnswer() {
    // given
    anthropic.stubConversationFor(
        OPUS,
        withThinking(read("toolu_1", "lantern:3(1)(a)"), "I read it.", "c2lnLTE="),
        notFound("toolu_2", "the sale"));

    // when
    var thrown = catchThrowable(() -> check.run(QUESTION, SCRIPTED_MODEL));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("The resumed run of before-sale ended with NOT_FOUND, not with an answer");
  }

  @Test
  void shouldRefuseAQuestionThatIsNoneOfTheDataset() {
    // when
    var thrown = catchThrowable(() -> check.run("befor-sale", SCRIPTED_MODEL));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The dataset has no question befor-sale");
    assertThat(anthropic.messageRequests()).isEmpty();
  }
}
