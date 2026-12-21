package com.agentlab.platform.checkpoint;

import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.StageOutputs;

import java.util.Optional;

public interface RunHold extends StageOutputs {

  Optional<EarlierRun> earlierRun();

  void release(PaidUsage usage);

  void discard();
}
