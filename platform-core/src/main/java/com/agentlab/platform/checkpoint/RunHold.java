package com.agentlab.platform.checkpoint;

import java.util.Optional;

public interface RunHold extends StageOutputs {

  Optional<EarlierRun> earlierRun();

  void release(PaidUsage usage);

  void discard();
}
