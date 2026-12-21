package com.agentlab.platform.run;

import java.util.Optional;

public interface StageOutputs {

  StageOutputs NONE =
      new StageOutputs() {
        @Override
        public Optional<String> find(String stage, String input) {
          return Optional.empty();
        }

        @Override
        public void save(SavedStage stage, PaidUsage usage) {}
      };

  Optional<String> find(String stage, String input);

  void save(SavedStage stage, PaidUsage usage);
}
