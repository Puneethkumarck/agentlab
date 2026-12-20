package com.agentlab.platform.answer;

import static com.agentlab.platform.answer.AnswerFixtures.ERRORS;
import static com.agentlab.platform.answer.AnswerFixtures.REPLY;
import static com.agentlab.platform.answer.AnswerFixtures.ask;
import static com.agentlab.platform.answer.AnswerFixtures.finalAnswer;
import static com.agentlab.platform.answer.AnswerFixtures.replyJson;
import static com.agentlab.platform.answer.AnswerFixtures.toolResults;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCalls;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.answer.AnswerFixtures.Reply;
import com.agentlab.platform.answer.AnswerFixtures.ReplyRun;
import com.agentlab.platform.test.model.ScriptedChatModel;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;

class FinalAnswerFlowTest {

  private static final String UNREADABLE_ARGUMENTS = "{\"text\":[1,2]}";
  private static final String READ_MAIN = "{\"path\":\"Main.java\"}";

  private final ReplyRun run = ReplyRun.start();

  @Test
  void shouldEndLoopWithValidAnswer() {
    // given
    var model =
        ScriptedChatModel.replying(
            toolCall("call-1", "read_file", READ_MAIN), finalAnswer("Main.java"));

    // when
    ask(model, run);

    // then
    assertThat(run.answer().answer()).contains(REPLY);
    assertThat(model.prompts()).hasSize(2);
  }

  @Test
  void shouldRepairAnswerThatBreaksTheAgentsRules() {
    // given
    var model =
        ScriptedChatModel.replying(
            toolCall("call-1", "read_file", READ_MAIN),
            finalAnswer("Other.java"),
            finalAnswer("Main.java"));

    // when
    ask(model, run);

    // then
    assertThat(run.answer().answer()).contains(REPLY);
    assertThat(toolResults(model, 2))
        .containsExactly(
            new ToolResponse(
                "call-final", "final_answer", ERRORS.invalid(List.of("Not read: Other.java"))));
  }

  @Test
  void shouldKeepSecondInvalidAnswerWithItsProblems() {
    // given
    var model = ScriptedChatModel.replying(finalAnswer("A.java"), finalAnswer("B.java"));

    // when
    ask(model, run);

    // then
    assertThat(run.answer().answer()).contains(new Reply("It is in Main.", "B.java"));
    assertThat(run.answer().problems()).containsExactly("Not read: B.java");
    assertThat(model.prompts()).hasSize(2);
  }

  @Test
  void shouldKeepOtherToolsResultWhenRepairingMixedTurn() {
    // given
    var model =
        ScriptedChatModel.replying(
            toolCalls(
                new ToolCall("call-1", "function", "read_file", READ_MAIN),
                new ToolCall("call-2", "function", "final_answer", replyJson("Other.java"))),
            finalAnswer("Main.java"));

    // when
    ask(model, run);

    // then
    assertThat(run.answer().answer()).contains(REPLY);
    assertThat(toolResults(model, 1))
        .containsExactly(
            AnswerFixtures.LOOKUP_RESPONSE, AnswerFixtures.repaired("Not read: Other.java"));
  }

  @Test
  void shouldRepairArgumentsThatCannotBeRead() {
    // given
    var model =
        ScriptedChatModel.replying(
            toolCall("call-1", "read_file", READ_MAIN),
            toolCall("call-2", "final_answer", UNREADABLE_ARGUMENTS),
            finalAnswer("Main.java"));

    // when
    ask(model, run);

    // then
    assertThat(run.answer().answer()).contains(REPLY);
    assertThat(toolResults(model, 2))
        .containsExactly(AnswerFixtures.repaired(RunAnswer.UNREADABLE));
  }

  @Test
  void shouldRemindModelWhoseReplyEndsWithoutAnswer() {
    // given
    var model =
        ScriptedChatModel.replying(
            toolCall("call-1", "read_file", READ_MAIN),
            text("It is in Main."),
            finalAnswer("Main.java"));

    // when
    ask(model, run);

    // then
    assertThat(run.answer().answer()).contains(REPLY);
    assertThat(model.prompts().get(2).getInstructions())
        .endsWith(new AssistantMessage("It is in Main."), new UserMessage(ERRORS.missing()));
  }

  @Test
  void shouldKeepTheReminderInLaterRequests() {
    // given
    var model =
        ScriptedChatModel.replying(
            text("It is in Main."),
            toolCall("call-1", "read_file", READ_MAIN),
            finalAnswer("Main.java"));

    // when
    ask(model, run);

    // then
    var reminded = model.prompts().get(1).getInstructions();
    assertThat(model.prompts().get(2).getInstructions())
        .startsWith(reminded.toArray(Message[]::new))
        .hasSize(reminded.size() + 2);
  }

  @Test
  void shouldNotSendEmptyReplyBackWithTheReminder() {
    // given
    var model =
        ScriptedChatModel.replying(new ChatResponse(List.of()), new ChatResponse(List.of()));

    // when
    ask(model, run);

    // then
    assertThat(run.answer().answer()).isEmpty();
    assertThat(model.prompts()).hasSize(2);
    assertThat(model.prompts().get(1).getInstructions())
        .containsExactly(
            new UserMessage("Where is the entry point?"), new UserMessage(ERRORS.missing()));
  }

  @Test
  void shouldRepairUnreadableArgumentsThatFollowAnAnswerGivenBesideAnotherTool() {
    // given
    var model =
        ScriptedChatModel.replying(
            toolCalls(
                new ToolCall("call-1", "function", "read_file", READ_MAIN),
                new ToolCall("call-2", "function", "final_answer", replyJson("Main.java"))),
            toolCall("call-2", "final_answer", UNREADABLE_ARGUMENTS),
            finalAnswer("Main.java"));

    // when
    ask(model, run);

    // then
    assertThat(run.answer().answer()).contains(REPLY);
    assertThat(toolResults(model, 2))
        .containsExactly(AnswerFixtures.repaired(RunAnswer.UNREADABLE));
  }

  @Test
  void shouldGiveUnreadableArgumentsTheAgentsToolErrorWhenRepairIsSpent() {
    // given
    var model =
        ScriptedChatModel.replying(
            text("It is in Main."),
            toolCalls(
                new ToolCall("call-1", "function", "read_file", READ_MAIN),
                new ToolCall("call-2", "function", "final_answer", UNREADABLE_ARGUMENTS)),
            finalAnswer("Main.java"));

    // when
    ask(model, run);

    // then
    assertThat(run.answer().answer()).contains(REPLY);
    assertThat(toolResults(model, 2))
        .containsExactly(
            AnswerFixtures.LOOKUP_RESPONSE,
            new ToolResponse(
                "call-2",
                "final_answer",
                "{\"error\":{\"code\":\"AGL-TST-0107\","
                    + "\"message\":\"The final_answer tool failed\","
                    + "\"fix\":\"Check the arguments against the tool's schema;"
                    + " do not retry the same call.\"}}"));
  }
}
