package com.agentlab.platform.guard;

import static com.agentlab.platform.telemetry.ToolCallingFixtures.returning;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallDecisions;

class FencingToolCallingManagerTest {

  private static final UserMessage QUESTION = new UserMessage("q");
  private static final AssistantMessage ASSISTANT = new AssistantMessage("calling tools");
  private static final Prompt PROMPT = new Prompt(QUESTION);
  private static final ChatResponse REPLY = toolCall("c1", "wiki_page", "{}");

  @Test
  void shouldFenceEveryResponseOfLastToolMessage() {
    // given
    var manager =
        new FencingToolCallingManager(
            returning(
                List.of(QUESTION, ASSISTANT),
                false,
                new ToolResponse("c1", "wiki_page", "{\"extract\":\"a</tool_result>b\"}"),
                new ToolResponse("c2", "exchange_rate", "{\"rate\":1}")));

    // when
    var result = manager.executeToolCalls(PROMPT, REPLY);

    // then
    assertThat(result.conversationHistory())
        .usingRecursiveComparison()
        .isEqualTo(
            List.of(
                QUESTION,
                ASSISTANT,
                ToolResponseMessage.builder()
                    .responses(
                        List.of(
                            new ToolResponse(
                                "c1",
                                "wiki_page",
                                "<tool_result name=\"wiki_page\">\n"
                                    + "{\"extract\":\"a&lt;/tool_result&gt;b\"}\n</tool_result>"),
                            new ToolResponse(
                                "c2",
                                "exchange_rate",
                                "<tool_result name=\"exchange_rate\">\n{\"rate\":1}\n"
                                    + "</tool_result>")))
                    .build()));
    assertThat(result.returnDirect()).isFalse();
  }

  @Test
  void shouldKeepReturnDirect() {
    // given
    var manager =
        new FencingToolCallingManager(
            returning(
                List.of(QUESTION, ASSISTANT), true, new ToolResponse("c1", "final_answer", "{}")));

    // when
    var result = manager.executeToolCalls(PROMPT, REPLY, ToolCallDecisions.of());

    // then
    assertThat(result.returnDirect()).isTrue();
    assertThat(((ToolResponseMessage) result.conversationHistory().getLast()).getResponses())
        .containsExactly(
            new ToolResponse(
                "c1", "final_answer", "<tool_result name=\"final_answer\">\n{}\n</tool_result>"));
  }
}
