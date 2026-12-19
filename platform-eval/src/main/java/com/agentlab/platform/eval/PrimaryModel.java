package com.agentlab.platform.eval;

import java.time.Duration;

@FunctionalInterface
public interface PrimaryModel {

  boolean awaitCallPermitted(Duration maxWait);
}
