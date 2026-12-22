package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.regulation.domain.search.ProvisionLookup;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class RunVersions {

  private static final int FORMAT_OF_THE_STATE = 1;

  private final RegulationPrompts prompts;
  private final ModelOptionsFactory options;
  private final ProvisionLookup lookup;

  String inUse() {
    return "%s,%s,%s,corpus@%s,state@%s"
        .formatted(
            options.modelId(),
            options.fallbackId(),
            prompts.versions(),
            lookup.corpusHash(),
            FORMAT_OF_THE_STATE);
  }
}
