package com.agentlab.platform.judge.testfixture.compliant;

import com.agentlab.platform.eval.testfixture.compliant.EvalUsesRun;
import com.agentlab.platform.guard.testfixture.FixtureFence;

public record JudgeUsesPlatform(EvalUsesRun eval, FixtureFence fence) {}
