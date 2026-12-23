package com.agentlab.newsdesk.test.config;

import com.agentlab.platform.test.clock.MovableClock;

import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
public class MovableClockConfiguration {

  @Bean
  @Primary
  MovableClock clockOfTheTest() {
    return new MovableClock(Instant.parse("2026-02-12T12:00:00Z"));
  }
}
