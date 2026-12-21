package com.agentlab.newsdesk;

import com.agentlab.newsdesk.test.config.WireMockProperties;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@ActiveProfiles("test")
public abstract class NewsdeskIntegrationTest {

  @DynamicPropertySource
  static void wireMock(DynamicPropertyRegistry registry) {
    WireMockProperties.register(registry);
    WireMockProperties.registerDatabase(registry);
  }
}
