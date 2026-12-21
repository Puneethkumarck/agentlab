package com.agentlab.platform.answer;

import static com.agentlab.platform.answer.AnswerFixtures.ERRORS;
import static com.agentlab.platform.answer.AnswerFixtures.REPLY;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.answer.AnswerFixtures.ReplyRun;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;

class FinalAnswerReminderTest {

  private static final UserMessage QUESTION = new UserMessage("question");

  private final FinalAnswerReminder reminder = new FinalAnswerReminder(ERRORS);

  @Test
  void shouldGiveHandWrittenLoopTheMessagesToSendNext() {
    // given
    var prompt = ReplyRun.start().prompt(QUESTION);

    // when
    var messages = reminder.remind(prompt, text("It is in Main."));

    // then
    assertThat(messages)
        .contains(
            List.of(
                QUESTION,
                new AssistantMessage("It is in Main."),
                new UserMessage(ERRORS.missing())));
  }

  @Test
  void shouldNotRemindRunThatHoldsAnAnswer() {
    // given
    var prompt = ReplyRun.answered(REPLY).prompt(QUESTION);

    // when
    var messages = reminder.remind(prompt, text("Done."));

    // then
    assertThat(messages).isEmpty();
  }
}
