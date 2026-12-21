package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.Judge;
import com.agentlab.platform.eval.JudgeInput;
import com.agentlab.platform.eval.JudgeVerdict;

record ReplyJudge(Judge judge) implements Judge {

  @Override
  public String model() {
    return judge.model();
  }

  @Override
  public String promptVersion() {
    return judge.promptVersion();
  }

  @Override
  public JudgeVerdict judge(JudgeInput input) {
    return judge.judge(
        new JudgeInput(AskedAnswer.parse(input.answer()).textAndDiagram(), input.sources()));
  }
}
