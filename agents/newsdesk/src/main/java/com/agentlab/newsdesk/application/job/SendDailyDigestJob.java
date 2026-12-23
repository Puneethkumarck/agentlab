package com.agentlab.newsdesk.application.job;

import com.agentlab.newsdesk.application.digest.DailyDigestHandler;

import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SendDailyDigestJob {

  private final DailyDigestHandler handler;

  @Scheduled(
      initialDelayString = "${application.schedule.sendDailyDigest.initial-delay}",
      fixedDelayString = "${application.schedule.sendDailyDigest.fixed-delay}")
  @SchedulerLock(name = "sendDailyDigestTask", lockAtMostFor = "PT10M")
  void sendDailyDigest() {
    handler.sendNext();
  }
}
