package com.agentlab.platform.checkpoint;

public interface CheckpointStore {

  RunHold claim(RunClaim claim);
}
