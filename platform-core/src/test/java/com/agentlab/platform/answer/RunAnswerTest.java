package com.agentlab.platform.answer;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;

import java.util.List;

import org.junit.jupiter.api.Test;

class RunAnswerTest {

  private final RunContext run =
      RunContext.start(RunId.random(), RunBudget.defaults(), FinalAnswerCallback.NAME);

  @Test
  void shouldNotRepairAgainWhenTheRepairWasUsedBefore() {
    // given
    var answer = RunAnswer.<String>goOn(run, given -> List.of(), null, true);

    // when
    var repairs = answer.startRepair();

    // then
    assertThat(repairs).isFalse();
    assertThat(answer.isRepairUsed()).isTrue();
  }

  @Test
  void shouldKeepTheAnswerGivenBefore() {
    // given
    var answer = RunAnswer.goOn(run, given -> List.of(), "42", false);

    // when
    var kept = answer.answer();

    // then
    assertThat(kept).contains("42");
    assertThat(answer.isRepairUsed()).isFalse();
  }
}
