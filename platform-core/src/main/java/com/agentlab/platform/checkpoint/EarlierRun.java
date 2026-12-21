package com.agentlab.platform.checkpoint;

import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.RunId;

public record EarlierRun(RunId id, PaidUsage usage) {}
