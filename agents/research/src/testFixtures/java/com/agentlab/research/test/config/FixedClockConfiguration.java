package com.agentlab.research.test.config;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FIXED_CLOCK;

import java.time.Clock;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
public class FixedClockConfiguration {

  @Bean
  @Primary
  Clock fixedClock() {
    return FIXED_CLOCK;
  }
}
