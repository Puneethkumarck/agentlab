package com.agentlab.regulation.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.messages.UserMessage;

class ChangedResultTest {

  private static final ToolCall FIRST = new ToolCall("toolu_1", "function", "search", "{}");
  private static final ToolCall SECOND = new ToolCall("toolu_2", "function", "read", "{}");
  private static final AssistantMessage ASKED =
      AssistantMessage.builder().toolCalls(List.of(FIRST, SECOND)).build();

  @Test
  void shouldLeaveOnlyTheOtherLookupsToRun() {
    // given
    var changed = new ChangedResult("toolu_1", "other");

    // when
    var others = changed.otherLookups(ASKED);

    // then
    assertThat(others.getToolCalls()).containsExactly(SECOND);
  }

  @Test
  void shouldPutTheChangedResultInTheOrderAsked() {
    // given
    var before = List.<Message>of(new UserMessage("What is a lamp?"));
    var given = new ToolResponse("toolu_2", "read", "a lamp");

    // when
    var history = new ChangedResult("toolu_1", "a < b").history(before, ASKED, List.of(given));

    // then
    var fenced = "<tool_result name=\"search\">\na &lt; b\n</tool_result>";
    assertThat(history)
        .containsExactly(
            before.getFirst(),
            ASKED,
            ToolResponseMessage.builder()
                .responses(List.of(new ToolResponse("toolu_1", "search", fenced), given))
                .build());
  }

  @Test
  void shouldBeForNoReplyThatAskedForOtherLookups() {
    // given
    var changed = new ChangedResult("toolu_9", "other");

    // when
    var isFor = changed.isFor(ASKED);

    // then
    assertThat(isFor).isFalse();
  }
}
