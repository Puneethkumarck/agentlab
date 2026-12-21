package com.agentlab.platform.checkpoint;

import com.agentlab.platform.run.RunId;

import java.time.Duration;

public record RunClaim(
    CheckpointKey key, RunId runId, String pinnedModel, Duration timeout, boolean fresh) {}
