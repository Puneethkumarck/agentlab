package com.agentlab.platform.eval;

import java.time.Duration;

@FunctionalInterface
public interface PrimaryModel {

  boolean awaitClosedCircuit(Duration maxWait);
}
