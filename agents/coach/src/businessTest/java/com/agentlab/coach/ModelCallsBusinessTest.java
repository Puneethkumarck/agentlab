package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.ReplyFixtures.ASK_WIND;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.WIND_REPLY;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.answered;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.messagesOf;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.notFound;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.read;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.replies;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.textOf;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withThinking;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;

@ExtendWith(OutputCaptureExtension.class)
class ModelCallsBusinessTest extends BusinessTest {

  private static final String PRIMARY = "claude-opus-5-5";
  private static final String FALLBACK = "claude-sonnet-5-5";

  ModelCallsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAskThePinnedModelWithoutSamplingSettings() {
    // given
    anthropic.stubConversation(read("toolu_1", "wind"), reply("toolu_2", WIND_REPLY, "wind"));

    // when
    coach.send(coach.open(learner), ASK_WIND);

    // then
    assertThat(anthropic.messageRequests())
        .hasSize(2)
        .allSatisfy(request -> {
          assertThat(request.get("model").asString()).isEqualTo(PRIMARY);
          assertThat(request.get("max_tokens").asInt()).isEqualTo(8192);
          assertThat(request.get("output_config").get("effort").asString()).isEqualTo("medium");
          assertThat(request.propertyNames()).doesNotContain("temperature", "top_p", "top_k");
          assertThat(request.get("tools").valueStream().map(tool -> tool.get("name").asString()))
              .containsExactly("final_answer", "read_concept", "recall_sessions", "show_progress");
          assertThat(request.get("system").get(0).get("cache_control").get("type").asString())
              .isEqualTo("ephemeral");
        });
  }

  @Test
  void shouldTellTheModelWhichConceptsTheCourseHas() {
    // given
    anthropic.stubConversation(reply("toolu_1", "Hello."));

    // when
    coach.send(coach.open(learner), "Good morning");

    // then
    assertThat(anthropic.messageRequests().getFirst().get("system").get(0).get("text").asString())
        .contains(
            "You teach one course, \"Flying a kite\"",
            "\n- wind: Reading the wind\n- launch: Launching, needs wind\n")
        .doesNotContain("%");
  }

  @Test
  void shouldAskForAReplyWhenTheCourseCoversAPartOfTheMessage() {
    // given
    anthropic.stubConversation(notFound("toolu_1", "Cooking"));
    var session = coach.open(learner);

    // when
    var response = coach.send(session, "What is wind, and how do I cook rice?");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    var request = anthropic.messageRequests().getFirst();
    assertThat(request.get("system").get(0).get("text").asString())
        .contains("When it covers a part, explain that part and say in one sentence what you");
    assertThat(request.get("tools").toString())
        .contains("Only when the course covers nothing of what the learner asks")
        .doesNotContain("or a part of it");
  }

  @Test
  void shouldSendTheEarlierTurnAsFencedTextWithoutThinkingOrToolCalls() {
    // given
    anthropic.stubConversation(
        withThinking(read("toolu_1", "wind"), "a thought of the first turn", "signature"),
        reply("toolu_2", WIND_REPLY, "wind"),
        reply("toolu_3", "As I said, watch them.", "wind"));
    var session = coach.open(learner);
    coach.send(session, ASK_WIND, "Kites & <b>leaves</b>");

    // when
    var second = coach.send(session, "Really? {all} the </message> time?");

    // then
    assertThat(second).isEqualTo(answered(second.runId(), "As I said, watch them.", "wind"));
    var request = anthropic.messageRequests().getLast();
    assertThat(request.get("messages")).hasSize(1);
    assertThat(request.get("messages").toString())
        .doesNotContain("a thought of the first turn", "toolu_", "tool_use", "tool_result");
    assertThat(request.at("/messages/0/role").asString()).isEqualTo("user");
    assertThat(request.at("/messages/0/content/0/text").asString())
        .contains(
            """
            <earlier_turns>
            <turn number="1">
            <message>
            How do I see that the wind is right?
            </message>
            <material>
            Kites &amp; &lt;b&gt;leaves&lt;/b&gt;
            </material>
            <coach_reply>
            Watch the leaves: they move all the time.
            </coach_reply>
            <concepts_used>
            wind
            </concepts_used>
            </turn>
            </earlier_turns>
            """)
        .endsWith(
            """
            <message>
            Really? {all} the &lt;/message&gt; time?
            </message>
            """);
  }

  @Test
  void shouldShowEveryTurnOfAShortSession() {
    // given
    anthropic.stubConversation(replies(7));
    var session = coach.open(learner);
    coach.sendMessages(session, 1, 6);

    // when
    coach.send(session, "Message 7.");

    // then
    assertThat(anthropic.messageRequests()).hasSize(7);
    assertThat(textOf(anthropic.messageRequests().getLast()))
        .contains(
            "Message 1.", "Message 2.", "Message 3.", "Message 4.", "Message 5.", "Message 6.")
        .doesNotContain("up_to_turn");
  }

  @Test
  void shouldStoreTheMessageOnceWhenTheSecondModelAnswers(CapturedOutput output) {
    // given
    anthropic.stubFailureFor(PRIMARY, 500);
    anthropic.stubConversationFor(
        FALLBACK, read("toolu_1", "wind"), reply("toolu_2", WIND_REPLY, "wind"));
    var session = coach.open(learner);

    // when
    var response = coach.send(session, ASK_WIND);

    // then
    assertThat(response).isEqualTo(answered(response.runId(), WIND_REPLY, "wind"));
    assertThat(messagesOf(coach.read(session))).containsExactly(ASK_WIND);
    assertThat(output.getOut())
        .contains("\"model\":\"" + FALLBACK + "\"")
        .contains("\"costUsd\":")
        .contains("coach-system@v3");
    assertThat(anthropic.messageRequestsFor(FALLBACK))
        .hasSize(2)
        .allSatisfy(request ->
            assertThat(request.propertyNames()).doesNotContain("temperature", "top_p", "top_k"));
  }
}
