package com.agentlab.platform.run;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public final class InMemoryStageOutputs implements StageOutputs {

  private final List<SavedStage> stages = new CopyOnWriteArrayList<>();
  private final List<PaidUsage> usages = new CopyOnWriteArrayList<>();

  public InMemoryStageOutputs(SavedStage... stages) {
    this.stages.addAll(List.of(stages));
  }

  public List<SavedStage> stages() {
    return List.copyOf(stages);
  }

  public List<PaidUsage> usages() {
    return List.copyOf(usages);
  }

  @Override
  public Optional<String> find(String stage, String input) {
    return stages.stream()
        .filter(saved -> saved.stage().equals(stage) && saved.input().equals(input))
        .map(SavedStage::output)
        .findFirst();
  }

  @Override
  public void save(SavedStage stage, PaidUsage usage) {
    stages.add(stage);
    usages.add(usage);
  }
}
