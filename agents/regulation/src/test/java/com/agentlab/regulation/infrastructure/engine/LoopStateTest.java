package com.agentlab.regulation.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.SavedLoop;
import com.agentlab.regulation.domain.answer.GivenSoFar;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.messages.part.OpaquePayload;
import org.springframework.ai.chat.messages.part.ReasoningPart;
import org.springframework.ai.chat.messages.part.TextPart;
import org.springframework.ai.chat.messages.part.ToolCallPart;

class LoopStateTest {

  @Test
  void shouldKeepEveryMessageWholeWhenTheStateIsCopied() throws Exception {
    // given
    var signed =
        new ReasoningPart(
            "Article 3 lists the duties.",
            null,
            new OpaquePayload("anthropic", "signature", "c2lnbmVk"),
            Map.of("index", "0"));
    var hidden =
        new ReasoningPart(null, null, new OpaquePayload("anthropic", "redacted", "aGlk"), Map.of());
    var call = new AssistantMessage.ToolCall("toolu_1", "function", "read_provision", "{\"a\":1}");
    var messages =
        List.<Message>of(
            new SystemMessage("You answer from the law."),
            new UserMessage("What does a keeper do?"),
            AssistantMessage.builder()
                .parts(List.of(signed, hidden, TextPart.of("I look."), ToolCallPart.of(call)))
                .properties(Map.of("stopReason", "tool_use"))
                .build(),
            ToolResponseMessage.builder()
                .responses(List.of(new ToolResponse("toolu_1", "read_provision", "test it")))
                .build());

    // when
    var copy = LoopState.serializer().cloneObject(Map.of(LoopState.MESSAGES, messages));

    // then
    assertThat(copy.messages()).isEqualTo(messages);
    assertThat(((AssistantMessage) copy.messages().get(2)).getParts())
        .containsExactly(signed, hidden, TextPart.of("I look."), ToolCallPart.of(call));
  }

  @Test
  void shouldKeepALateReplyWholeWhenTheStateIsCopied() throws Exception {
    // given
    var call = new AssistantMessage.ToolCall("toolu_1", "function", "read_provision", "{}");
    var signed =
        new ReasoningPart(
            "I read it.", null, new OpaquePayload("anthropic", "signature", "c2ln"), Map.of());
    var message = AssistantMessage.builder().parts(List.of(signed, ToolCallPart.of(call))).build();
    var late = new LateReply(message, "tool_use", 120);

    // when
    var copy = LoopState.serializer().cloneObject(Map.of(LoopState.LATE_REPLY, List.of(late)));

    // then
    assertThat(copy.lateReply()).isEqualTo(late);
  }

  @Test
  void shouldKeepTheChangedResultOfABranch() throws Exception {
    // given
    var progress =
        new RunProgress(
            RunId.random(),
            new SavedLoop(1, 100, null, false, List.of()),
            new GivenSoFar(List.of(), List.of(), ""),
            null,
            false,
            0);
    var changed = new ChangedResult("toolu_1", "other");
    var saved = LoopState.goingOn(List.of(new UserMessage("What is a lamp?")), progress);

    // when
    var copy = LoopState.serializer().cloneObject(LoopState.branched(saved, progress, changed));

    // then
    assertThat(copy.changedResult()).contains(changed);
    assertThat(copy.progress()).isEqualTo(progress);
  }
}
