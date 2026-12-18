package com.agentlab.research.infrastructure.client.frankfurter;

import com.agentlab.research.application.config.ClientProperties;
import com.agentlab.research.infrastructure.client.frankfurter.mapper.FrankfurterRateMapperImpl;
import com.agentlab.research.infrastructure.config.ResilienceConfiguration;
import com.agentlab.research.test.config.FixedClockConfiguration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

@SpringBootTest(
    classes = {
      FrankfurterExchangeRateAdapter.class,
      FrankfurterRateMapperImpl.class,
      ResilienceConfiguration.class,
      FixedClockConfiguration.class,
      FrankfurterClientIntegrationTest.Wiring.class
    })
abstract class FrankfurterClientIntegrationTest {

  @TestConfiguration(proxyBeanMethods = false)
  @EnableConfigurationProperties(ClientProperties.class)
  static class Wiring {

    @Bean
    RestClient.Builder restClientBuilder() {
      return RestClient.builder();
    }
  }
}
