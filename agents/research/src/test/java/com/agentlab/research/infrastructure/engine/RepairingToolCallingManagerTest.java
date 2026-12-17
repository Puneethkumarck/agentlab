package com.agentlab.research.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunId;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.report.ReportValidator;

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
  private static final UserMessage QUESTION = new UserMessage("Hi");
  private static final ToolResponseMessage.ToolResponse RATE_RESPONSE =
      new ToolResponseMessage.ToolResponse("call-1", "exchange_rate", "{\"source\":0}");
  private static final ToolResponseMessage.ToolResponse FINAL_RESPONSE =
      new ToolResponseMessage.ToolResponse(
          "call-2", FinalAnswerTool.NAME, "Final answer recorded.");

  @Mock private ToolCallingManager delegate;

  @Test
  void shouldRepairInvalidFinalAnswerCalledBesideAnotherTool() {
    // given
    var run = runWith(new FinalAnswer("8.51 EUR.", List.of(new Citation(3))));
    var prompt = prompt(run);
    given(delegate.executeToolCalls(prompt, RESPONSE))
        .willReturn(result(false, RATE_RESPONSE, FINAL_RESPONSE));

    // when
    var result = manager().executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(
            result(
                false,
                RATE_RESPONSE,
                repaired("Citation 3 points to no source fetched in this run")));
    assertThat(run.finalAnswer()).isEmpty();
  }

  @Test
  void shouldRepairFinalAnswerWhoseArgumentsCouldNotBeRead() {
    // given
    var run = ResearchRunContext.start(RunId.random(), RunBudget.defaults(), event -> {});
    var prompt = prompt(run);
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(result(true, FINAL_RESPONSE));

    // when
    var result = manager().executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(result(false, repaired(RepairingToolCallingManager.UNREADABLE)));
  }

  @Test
  void shouldPassSecondInvalidAnswerThrough() {
    // given
    var answer = new FinalAnswer("8.51 EUR.", List.of());
    var run = runWith(answer);
    run.startRepair();
    run.recordFinalAnswer(answer);
    var prompt = prompt(run);
    var direct = result(true, FINAL_RESPONSE);
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(direct);

    // when
    var result = manager().executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result).isSameAs(direct);
  }

  @Test
  void shouldPassValidAnswerThrough() {
    // given
    var prompt = prompt(runWith(FinalAnswer.notAnswerable("the BTC/EUR exchange rate")));
    var direct = result(true, FINAL_RESPONSE);
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(direct);

    // when
    var result = manager().executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result).isSameAs(direct);
  }

  @Test
  void shouldPassThroughTurnWithoutFinalAnswer() {
    // given
    var prompt =
        prompt(ResearchRunContext.start(RunId.random(), RunBudget.defaults(), event -> {}));
    var turn = result(false, RATE_RESPONSE);
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(turn);

    // when
    var result = manager().executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result).isSameAs(turn);
  }

  @Test
  void shouldPassThroughPromptWithoutRun() {
    // given
    var prompt = new Prompt(List.<Message>of(QUESTION));
    var direct = result(true, FINAL_RESPONSE);
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(direct);

    // when
    var result = manager().executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result).isSameAs(direct);
  }

  private RepairingToolCallingManager manager() {
    return new RepairingToolCallingManager(delegate, new ReportValidator());
  }

  private static ResearchRunContext runWith(FinalAnswer answer) {
    var run = ResearchRunContext.start(RunId.random(), RunBudget.defaults(), event -> {});
    run.recordFinalAnswer(answer);
    return run;
  }

  private static Prompt prompt(ResearchRunContext run) {
    return new Prompt(
        List.<Message>of(QUESTION),
        ToolCallingChatOptions.builder().toolContext(run.asToolContext()).build());
  }

  private static ToolResponseMessage.ToolResponse repaired(String problems) {
    return new ToolResponseMessage.ToolResponse(
        "call-2",
        FinalAnswerTool.NAME,
        RepairingToolCallingManager.error(problems, RepairingToolCallingManager.FIX));
  }

  private static ToolExecutionResult result(
      boolean returnDirect, ToolResponseMessage.ToolResponse... responses) {
    return ToolExecutionResult.builder()
        .conversationHistory(
            List.of(QUESTION, ToolResponseMessage.builder().responses(List.of(responses)).build()))
        .returnDirect(returnDirect)
        .build();
  }
}
