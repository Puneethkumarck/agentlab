package com.agentlab.regulation.application.job;

import com.agentlab.regulation.application.question.OldRunsHandler;

import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DeleteOldRunsJob {

  private final OldRunsHandler handler;

  @Scheduled(
      initialDelayString = "${application.schedule.delete-old-runs.initial-delay}",
      fixedDelayString = "${application.schedule.delete-old-runs.fixed-delay}")
  @SchedulerLock(name = "deleteOldRunsTask", lockAtMostFor = "PT10M")
  void deleteOldRuns() {
    handler.deleteOldRuns();
  }
}
