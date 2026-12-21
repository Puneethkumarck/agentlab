package com.agentlab.platform.checkpoint;

import com.agentlab.platform.run.InMemoryStageOutputs;
import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.SavedStage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public final class InMemoryCheckpointStore implements CheckpointStore {

  private final List<RunClaim> claims = new ArrayList<>();
  private final InMemoryStageOutputs outputs;
  private final @Nullable EarlierRun earlierRun;
  private @Nullable PaidUsage released;
  private boolean discarded;

  public InMemoryCheckpointStore() {
    this(null);
  }

  public InMemoryCheckpointStore(@Nullable EarlierRun earlierRun, SavedStage... stages) {
    this.earlierRun = earlierRun;
    this.outputs = new InMemoryStageOutputs(stages);
  }

  public List<RunClaim> claims() {
    return List.copyOf(claims);
  }

  public List<SavedStage> stages() {
    return outputs.stages();
  }

  public Optional<PaidUsage> released() {
    return Optional.ofNullable(released);
  }

  public boolean isDiscarded() {
    return discarded;
  }

  @Override
  public RunHold claim(RunClaim claim) {
    claims.add(claim);
    return new Hold();
  }

  private final class Hold implements RunHold {

    @Override
    public Optional<EarlierRun> earlierRun() {
      return Optional.ofNullable(earlierRun);
    }

    @Override
    public Optional<String> find(String stage, String input) {
      return outputs.find(stage, input);
    }

    @Override
    public void save(SavedStage stage, PaidUsage usage) {
      outputs.save(stage, usage);
    }

    @Override
    public void release(PaidUsage usage) {
      released = usage;
    }

    @Override
    public void discard() {
      discarded = true;
    }
  }
}
