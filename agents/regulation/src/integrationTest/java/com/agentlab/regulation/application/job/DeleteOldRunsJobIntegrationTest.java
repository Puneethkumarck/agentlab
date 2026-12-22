package com.agentlab.regulation.application.job;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.RegulationIntegrationTest;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;

class DeleteOldRunsJobIntegrationTest extends RegulationIntegrationTest {

  @Autowired private ScheduledTaskHolder schedule;

  @Test
  void shouldRunOnceADay() {
    // when
    var tasks = schedule.getScheduledTasks();

    // then
    assertThat(tasks)
        .extracting(ScheduledTask::getTask)
        .singleElement()
        .isInstanceOfSatisfying(
            FixedDelayTask.class,
            task -> assertThat(task.getIntervalDuration()).isEqualTo(Duration.ofDays(1)));
  }
}
