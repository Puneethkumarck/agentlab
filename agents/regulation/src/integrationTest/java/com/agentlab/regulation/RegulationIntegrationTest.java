package com.agentlab.regulation;

import com.agentlab.regulation.test.config.TestProperties;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(properties = TestProperties.MADE_UP_ACT)
@ActiveProfiles("test")
public abstract class RegulationIntegrationTest {

  @DynamicPropertySource
  static void settings(DynamicPropertyRegistry registry) {
    TestProperties.register(registry);
  }
}
