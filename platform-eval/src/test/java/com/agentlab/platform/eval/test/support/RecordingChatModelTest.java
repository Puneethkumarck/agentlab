package com.agentlab.platform.eval.test.support;

import static com.agentlab.platform.judge.test.JudgeModelFixtures.JUDGE_MODEL;
import static com.agentlab.platform.judge.test.JudgeModelFixtures.PRICES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.run.TokenUsage;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

class RecordingChatModelTest {

  private static final Prompt PROMPT =
      new Prompt("Hello", ChatOptions.builder().model(JUDGE_MODEL).build());

  @Test
  void shouldListTheModelOfACallThatFailed() {
    // given
    ChatModel down =
        ignored -> {
          throw new IllegalStateException("down");
        };
    var recorder = new RecordingChatModel(down, () -> PRICES);

    // when
    var failure = catchThrowable(() -> recorder.call(PROMPT));

    // then
    var recording = recorder.recording();
    assertThat(failure).hasMessage("down");
    assertThat(recording)
        .isEqualTo(
            new RecordingChatModel.Recording(
                List.of(),
                List.of(),
                List.of(JUDGE_MODEL),
                TokenUsage.NONE,
                BigDecimal.ZERO,
                recording.exchanges()));
  }
}
