package com.agentlab.platform.answer;

import static com.agentlab.platform.answer.AnswerFixtures.ERRORS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.platform.answer.AnswerFixtures.ReplyRun;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

@ExtendWith(MockitoExtension.class)
class FinalAnswerReminderAdvisorTest {

  private static final ChatClientResponse TEXT_REPLY =
      ChatClientResponse.builder()
          .chatResponse(
              new ChatResponse(List.of(new Generation(new AssistantMessage("no answer")))))
          .build();

  @Mock private CallAdvisorChain chain;

  @Test
  void shouldNotRemindStoppedRun() {
    // given
    var request = ReplyRun.stopped().request();
    given(chain.nextCall(request)).willReturn(TEXT_REPLY);

    // when
    var response =
        new FinalAnswerReminderAdvisor(new FinalAnswerReminder(ERRORS)).adviseCall(request, chain);

    // then
    assertThat(response).isEqualTo(TEXT_REPLY);
    then(chain).should().nextCall(request);
    then(chain).shouldHaveNoMoreInteractions();
  }

  @Test
  void shouldRemindRunningRunOnce() {
    // given
    var request = ReplyRun.start().request();
    var advisor = new FinalAnswerReminderAdvisor(new FinalAnswerReminder(ERRORS));
    given(chain.nextCall(request)).willReturn(TEXT_REPLY);
    given(chain.copy(advisor)).willReturn(chain);
    given(chain.nextCall(argThat(next -> next.prompt().getInstructions().size() == 3)))
        .willReturn(TEXT_REPLY);

    // when
    advisor.adviseCall(request, chain);

    // then
    then(chain).should().nextCall(request);
    then(chain).should().nextCall(argThat(next -> next.prompt().getInstructions().size() == 3));
    then(chain).should().copy(advisor);
    then(chain).shouldHaveNoMoreInteractions();
  }
}
