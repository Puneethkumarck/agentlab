package com.agentlab.regulation.test.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ResumeCheckTest {

  @Test
  void shouldTakeTheQuestionToStopAndResume() {
    // when
    var question = ResumeCheck.wanted(List.of("--stop-and-resume=emt-interest"), true);

    // then
    assertThat(question).contains("emt-interest");
  }

  @Test
  void shouldLeaveOtherArgumentsToTheEval() {
    // when
    var question = ResumeCheck.wanted(List.of("--only=emt-interest"), true);

    // then
    assertThat(question).isEmpty();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "--stop-and-resume=|true|--stop-and-resume names no question",
        "--stop-and-resume=a --variant=graph|true|--stop-and-resume takes no other argument",
        "--stop-and-resume=a|false|Set ANTHROPIC_API_KEY to stop and resume a",
      })
  void shouldRefuseWhatWouldStartNothingUseful(String line, boolean hasKey, String message) {
    // when
    var thrown = catchThrowable(() -> ResumeCheck.wanted(List.of(line.split(" ")), hasKey));

    // then
    assertThat(thrown).isInstanceOf(IllegalArgumentException.class).hasMessage(message);
  }
}
