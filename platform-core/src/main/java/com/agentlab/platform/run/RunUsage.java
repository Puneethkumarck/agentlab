package com.agentlab.platform.run;

import java.time.Duration;

/** What a run has used so far: steps taken, tokens and wall-clock time. */
public record RunUsage(int steps, long tokens, Duration elapsed) {}
