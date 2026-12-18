package com.agentlab.research.infrastructure.engine;

import static com.agentlab.platform.telemetry.ToolCallingFixtures.result;
import static com.agentlab.research.infrastructure.engine.EngineFixtures.promptFor;
import static com.agentlab.research.infrastructure.engine.EngineFixtures.repaired;
import static com.agentlab.research.infrastructure.engine.EngineFixtures.runWith;
import static com.agentlab.research.infrastructure.engine.EngineFixtures.startedRun;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.report.ReportValidator;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;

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
  private RepairingToolCallingManager manager;

  @BeforeEach
  void wrapDelegate() {
    manager = new RepairingToolCallingManager(delegate, new ReportValidator());
  }

  @Test
  void shouldRepairInvalidFinalAnswerCalledBesideAnotherTool() {
    // given
    var run = runWith(new FinalAnswer("8.51 EUR.", List.of(new Citation(3))));
    var prompt = promptFor(run, QUESTION);
    given(delegate.executeToolCalls(prompt, RESPONSE))
        .willReturn(result(List.of(QUESTION), false, RATE_RESPONSE, FINAL_RESPONSE));

    // when
    var result = manager.executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(
            result(
                List.of(QUESTION),
                false,
                RATE_RESPONSE,
                repaired("Citation 3 points to no source fetched in this run")));
    assertThat(run.finalAnswer()).isEmpty();
  }

  @Test
  void shouldRepairFinalAnswerWhoseArgumentsCouldNotBeRead() {
    // given
    var run = startedRun();
    var prompt = promptFor(run, QUESTION);
    given(delegate.executeToolCalls(prompt, RESPONSE))
        .willReturn(result(List.of(QUESTION), true, FINAL_RESPONSE));

    // when
    var result = manager.executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(
            result(List.of(QUESTION), false, repaired(RepairingToolCallingManager.UNREADABLE)));
  }

  @Test
  void shouldPassSecondInvalidAnswerThrough() {
    // given
    var answer = new FinalAnswer("8.51 EUR.", List.of());
    var run = runWith(answer);
    run.startRepair();
    run.recordFinalAnswer(answer);
    var prompt = promptFor(run, QUESTION);
    var direct = result(List.of(QUESTION), true, FINAL_RESPONSE);
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(direct);

    // when
    var result = manager.executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result).isSameAs(direct);
  }

  @Test
  void shouldPassValidAnswerThrough() {
    // given
    var prompt =
        promptFor(runWith(FinalAnswer.notAnswerable("the BTC/EUR exchange rate")), QUESTION);
    var direct = result(List.of(QUESTION), true, FINAL_RESPONSE);
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(direct);

    // when
    var result = manager.executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result).isSameAs(direct);
  }

  @Test
  void shouldPassThroughTurnWithoutFinalAnswer() {
    // given
    var prompt = promptFor(startedRun(), QUESTION);
    var turn = result(List.of(QUESTION), false, RATE_RESPONSE);
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(turn);

    // when
    var result = manager.executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result).isSameAs(turn);
  }

  @Test
  void shouldPassThroughPromptWithoutRun() {
    // given
    var prompt = new Prompt(List.<Message>of(QUESTION));
    var direct = result(List.of(QUESTION), true, FINAL_RESPONSE);
    given(delegate.executeToolCalls(prompt, RESPONSE)).willReturn(direct);

    // when
    var result = manager.executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result).isSameAs(direct);
  }
}
