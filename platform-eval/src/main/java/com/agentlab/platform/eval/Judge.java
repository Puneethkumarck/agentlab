package com.agentlab.platform.eval;

public interface Judge {

  String model();

  String promptVersion();

  JudgeVerdict judge(JudgeInput input);
}
