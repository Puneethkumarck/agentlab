package com.agentlab.regulation.test.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.messages.part.MessagePart;
import org.springframework.ai.chat.messages.part.ReasoningPart;
import org.springframework.ai.chat.messages.part.TextPart;

class StoppableChatModelTest {

  private static final UserMessage ASKED = new UserMessage("What does a keeper do?");

  @Test
  void shouldTellAReplyWithoutItsReasoningFromTheWholeOne() {
    // given
    var text = List.<MessagePart>of(TextPart.of("A keeper tests."));
    var whole =
        List.<MessagePart>of(ReasoningPart.of("I read it."), TextPart.of("A keeper tests."));
    var without = AssistantMessage.builder().parts(text).build();
    var with = AssistantMessage.builder().parts(whole).build();
    var sentWhole = StoppableChatModel.sent(List.of(ASKED, with));

    // when
    var sent = StoppableChatModel.sent(List.of(ASKED, without));

    // then
    assertThat(sent).isNotEqualTo(sentWhole);
  }

  @Test
  void shouldCountTheReasoningOfEveryReply() {
    // given
    var one = List.<MessagePart>of(ReasoningPart.of("One."), TextPart.of("First."));
    var other = List.<MessagePart>of(ReasoningPart.of("Two."), TextPart.of("Second."));
    var first = AssistantMessage.builder().parts(one).build();
    var second = AssistantMessage.builder().parts(other).build();

    // when
    var parts = StoppableChatModel.reasoningParts(List.of(ASKED, first, second));

    // then
    assertThat(parts).isEqualTo(2);
  }
}
