package com.agentlab.platform.eval;

public interface Judge {

  String promptVersion();

  JudgeVerdict judge(JudgeInput input);
}
