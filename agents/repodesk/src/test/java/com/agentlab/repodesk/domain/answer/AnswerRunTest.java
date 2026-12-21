package com.agentlab.repodesk.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;

import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AnswerRunTest {

  private static final RunId RUN = RunId.random();
  private static final Source README =
      new Source("README.md", "https://github.com/acme/shop/blob/abc/README.md");

  @ParameterizedTest
  @CsvSource({
    "One. Two. Three., One. Two. Three., Details.",
    "One. Two. Three. Four `a. B`. Five., One. Two. Three., 'Four `a. B`. Five.\n\nDetails.'",
    "One. Two. Three. 🙂, One. Two. Three. 🙂, Details.",
    "'One:\n- two\n- three\n- four', 'One:\n- two\n- three', '- four\n\nDetails.'"
  })
  void shouldMoveWhatFollowsTheThirdSentenceToTheDetails(
      String given, String plain, String details) {
    // given
    var answer = new FinalAnswer(AnswerKind.CODE, given, "Details.", null, null, List.of(1), null);

    // when
    var run = AnswerRun.answered(RUN, answer, List.of(README));

    // then
    assertThat(run)
        .isEqualTo(
            new AnswerRun.Answered(
                RUN, new Answer(AnswerKind.CODE, plain, details, null, null, List.of(README))));
  }
}
