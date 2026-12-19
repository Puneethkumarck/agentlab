package com.agentlab.platform.answer;

import static com.agentlab.platform.answer.AnswerFixtures.ERRORS;
import static com.agentlab.platform.answer.AnswerFixtures.FINAL_RESPONSE;
import static com.agentlab.platform.answer.AnswerFixtures.LOOKUP_RESPONSE;
import static com.agentlab.platform.answer.AnswerFixtures.REPLY;
import static com.agentlab.platform.answer.AnswerFixtures.repaired;
import static com.agentlab.platform.telemetry.ToolCallingFixtures.result;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.platform.answer.AnswerFixtures.ReplyRun;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;

@ExtendWith(MockitoExtension.class)
class RepairingToolCallingManagerTest {

  private static final ChatResponse RESPONSE = new ChatResponse(List.of());
  private static final UserMessage QUESTION = new UserMessage("Hi");

  @Mock private ToolCallingManager delegate;
  private RepairingToolCallingManager manager;

  @BeforeEach
  void wrapDelegate() {
    manager = new RepairingToolCallingManager(delegate, ERRORS);
  }

  @Test
  void shouldRepairInvalidFinalAnswerCalledBesideAnotherTool() {
    // given
    var run = ReplyRun.answered(REPLY);
    var prompt = run.prompt(QUESTION);
    given(delegate.executeToolCalls(prompt, RESPONSE))
        .willReturn(result(List.of(QUESTION), false, LOOKUP_RESPONSE, FINAL_RESPONSE));

    // when
    var result = manager.executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(
            result(List.of(QUESTION), false, LOOKUP_RESPONSE, repaired("Not read: Main.java")));
    assertThat(run.answer().answer()).isEmpty();
  }

  @Test
  void shouldRepairFinalAnswerWhoseArgumentsCouldNotBeRead() {
    // given
    var run = ReplyRun.start();
    var prompt = run.prompt(QUESTION);
    given(delegate.executeToolCalls(prompt, RESPONSE))
        .willReturn(result(List.of(QUESTION), true, FINAL_RESPONSE));

    // when
    var result = manager.executeToolCalls(prompt, RESPONSE);

    // then
    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(result(List.of(QUESTION), false, repaired(FinalAnswerCallback.UNREADABLE)));
  }

  @Test
  void shouldPassSecondInvalidAnswerThrough() {
    // given
    var run = ReplyRun.answeredAfterRepair(REPLY);
    var prompt = run.prompt(QUESTION);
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
    var run = ReplyRun.answered(REPLY);
    run.read().add(REPLY.link());
    var prompt = run.prompt(QUESTION);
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
    var prompt = ReplyRun.start().prompt(QUESTION);
    var turn = result(List.of(QUESTION), false, LOOKUP_RESPONSE);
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
