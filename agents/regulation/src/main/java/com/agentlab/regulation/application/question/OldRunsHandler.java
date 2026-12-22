package com.agentlab.regulation.application.question;

import com.agentlab.regulation.application.config.SavedRunProperties;
import com.agentlab.regulation.domain.answer.SavedRunRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OldRunsHandler {

  private final SavedRunRepository savedRuns;
  private final SavedRunProperties properties;

  public void deleteOldRuns() {
    var deleted = savedRuns.deleteOlderThan(properties.keepDays());
    log.info("Deleted {} saved runs older than {} days", deleted, properties.keepDays());
  }
}
