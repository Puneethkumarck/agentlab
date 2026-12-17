package com.agentlab.platform.run;

import java.time.Duration;

public record RunUsage(int steps, long tokens, Duration elapsed) {}
