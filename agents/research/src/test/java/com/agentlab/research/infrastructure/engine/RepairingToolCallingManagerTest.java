package com.agentlab.research.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.platform.run.RunId;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.report.ReportValidator;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;

@ExtendWith(MockitoExtension.class)
class RepairingToolCallingManagerTest {

  private static final ChatResponse RESPONSE = new ChatResponse(List.of());
  private static final ToolResponseMessage.ToolResponse RATE_RESPONSE =
      new ToolResponseMessage.ToolResponse("call-1", "exchange_rate", "{\"source\":0}");
  private static final ToolResponseMessage.ToolResponse FINAL_RESPONSE =
      new ToolResponseMessage.ToolResponse("call-2", FinalAnswerTool.NAME, "Final answer recorded");

  @Mock private ToolCallingManager delegate;

  @Test
  void shouldReplaceOnlyFinalAnswerResultOnFirstInvalidAnswer() {
    // given
    var run = runWith(new FinalAnswer("8.51 EUR.", List.of(new Citation(3))));
    var prompt = prompt(run);
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(direct(history()));

    // when
    var result = manager().executeToolCalls(prompt, RESPONSE);

    // then
    var responses = ((ToolResponseMessage) result.conversationHistory().getLast()).getResponses();
    assertThat(result.returnDirect()).isFalse();
    assertThat(responses.getFirst()).isEqualTo(RATE_RESPONSE);
    assertThat(
            JsonMapper.builder()
                .build()
                .readValue(responses.get(1).responseData(), ToolError.class))
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0108",
                "Citation 3 points to no source fetched in this run",
                RepairingToolCallingManager.FIX));
    assertThat(run.finalAnswer()).isEmpty();
  }

  @Test
  void shouldPassSecondInvalidAnswerThrough() {
    // given
    var answer = new FinalAnswer("8.51 EUR.", List.of());
    var run = runWith(answer);
    run.startRepair();
    run.recordFinalAnswer(answer);
    var prompt = prompt(run);
    var direct = direct(history());
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(direct);

    // when
    var result = manager().executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result).isSameAs(direct);
    assertThat(run.finalAnswer()).contains(answer);
  }

  @Test
  void shouldPassValidAnswerThrough() {
    // given
    var run = runWith(FinalAnswer.notAnswerable("the BTC/EUR exchange rate"));
    var prompt = prompt(run);
    var direct = direct(history());
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(direct);

    // when
    var result = manager().executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result).isSameAs(direct);
  }

  @Test
  void shouldPassThroughPromptWithoutRun() {
    // given
    var prompt = new Prompt(List.<Message>of(new UserMessage("Hi")));
    var direct = direct(history());
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(direct);

    // when
    var result = manager().executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result).isSameAs(direct);
  }

  private RepairingToolCallingManager manager() {
    return new RepairingToolCallingManager(delegate, new ReportValidator());
  }

  private static RunContext runWith(FinalAnswer answer) {
    var run = new RunContext(RunId.random());
    run.recordFinalAnswer(answer);
    return run;
  }

  private static Prompt prompt(RunContext run) {
    return new Prompt(
        List.<Message>of(new UserMessage("Hi")),
        ToolCallingChatOptions.builder().toolContext(run.asToolContext()).build());
  }

  private static List<Message> history() {
    return List.of(
        new UserMessage("Hi"),
        ToolResponseMessage.builder().responses(List.of(RATE_RESPONSE, FINAL_RESPONSE)).build());
  }

  private static ToolExecutionResult direct(List<Message> history) {
    return ToolExecutionResult.builder().conversationHistory(history).returnDirect(true).build();
  }
}
