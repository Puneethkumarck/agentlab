package com.agentlab.research;

import com.agentlab.research.test.config.FixedClockConfiguration;
import com.agentlab.research.test.config.WireMockProperties;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@ActiveProfiles("test")
@Import(FixedClockConfiguration.class)
public abstract class ResearchIntegrationTest {

  @DynamicPropertySource
  static void wireMock(DynamicPropertyRegistry registry) {
    WireMockProperties.register(registry);
  }
}
