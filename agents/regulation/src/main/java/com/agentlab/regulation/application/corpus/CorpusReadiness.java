package com.agentlab.regulation.application.corpus;

import com.agentlab.regulation.domain.exceptions.LawsNotLoadedException;

import lombok.RequiredArgsConstructor;

import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CorpusReadiness {

  private final ApplicationAvailability availability;

  public void refuseUntilStored() {
    if (availability.getReadinessState() == ReadinessState.REFUSING_TRAFFIC) {
      throw LawsNotLoadedException.of();
    }
  }
}
