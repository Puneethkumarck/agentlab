package com.agentlab.coach.test.config;

import com.agentlab.coach.test.fixtures.SessionFixtures;
import com.agentlab.platform.test.clock.MovableClock;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
public class MovableClockConfiguration {

  @Bean
  @Primary
  MovableClock movableClock() {
    return new MovableClock(SessionFixtures.MONDAY);
  }
}
