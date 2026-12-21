package com.agentlab.platform.answer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;

import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.Step;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

@ExtendWith(MockitoExtension.class)
class FinishNoticeAdvisorTest {

  private static final UserMessage QUESTION = new UserMessage("question");

  private final FinishNoticeAdvisor advisor =
      new FinishNoticeAdvisor("Finish soon.", "Finish now.");
  private final RunContext run =
      RunContext.start(
          RunId.random(),
          new RunBudget(5, 60_000, Duration.ofMinutes(2)),
          FinalAnswerCallback.NAME);
  private final ChatClientRequest request =
      ChatClientRequest.builder()
          .prompt(
              new Prompt(
                  List.of(QUESTION),
                  ToolCallingChatOptions.builder()
                      .toolContext(Map.of(RunContext.KEY, run))
                      .build()))
          .build();

  @Mock private CallAdvisorChain chain;
  @Captor private ArgumentCaptor<ChatClientRequest> sent;

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "2 | Step 3 of 5. Finish soon.",
        "3 | Step 4 of 5. Finish now.",
        "4 | Step 5 of 5, the last one. Finish now."
      })
  void shouldAddTheNoticeAfterTheUnchangedMessages(int steps, String notice) {
    // given
    for (var step = 0; step < steps; step++) {
      run.reserveStep();
    }

    // when
    advisor.adviseCall(request, chain);

    // then
    then(chain).should().nextCall(sent.capture());
    assertThat(sent.getValue().prompt().getInstructions())
        .containsExactly(QUESTION, new UserMessage(notice));
  }

  @Test
  void shouldKeepAnEarlierNoticeInItsPlace() {
    // given
    var call = new AssistantMessage("call");
    var result = new UserMessage("result");
    var next =
        request
            .mutate()
            .prompt(request.prompt().mutate().messages(List.of(QUESTION, call, result)).build())
            .build();
    run.reserveStep();
    run.reserveStep();
    advisor.adviseCall(request, chain);
    run.reserveStep();

    // when
    advisor.adviseCall(next, chain);

    // then
    then(chain).should(times(2)).nextCall(sent.capture());
    assertThat(sent.getValue().prompt().getInstructions())
        .containsExactly(
            QUESTION,
            new UserMessage("Step 3 of 5. Finish soon."),
            call,
            result,
            new UserMessage("Step 4 of 5. Finish now."));
  }

  @Test
  void shouldAddTheNoticeWhenTheTokensAreNearlyUsed() {
    // given
    run.reserveStep();
    run.afterModelCall(20_000, Step.of());

    // when
    advisor.adviseCall(request, chain);

    // then
    then(chain).should().nextCall(sent.capture());
    assertThat(sent.getValue().prompt().getInstructions())
        .containsExactly(QUESTION, new UserMessage("Step 2 of 5, the last one. Finish now."));
  }

  @Test
  void shouldLeaveTheRequestWhenEnoughIsLeft() {
    // given
    run.reserveStep();

    // when
    advisor.adviseCall(request, chain);

    // then
    then(chain).should().nextCall(request);
  }

  @Test
  void shouldLeaveTheRequestOfAStoppedRun() {
    // given
    run.reserveStep();
    run.reserveStep();
    run.tripGuard();

    // when
    advisor.adviseCall(request, chain);

    // then
    then(chain).should().nextCall(request);
  }

  @Test
  void shouldLeaveARequestWithoutARun() {
    // given
    var plain = ChatClientRequest.builder().prompt(new Prompt("question")).build();

    // when
    advisor.adviseCall(plain, chain);

    // then
    then(chain).should().nextCall(plain);
  }
}
