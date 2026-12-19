package com.agentlab.platform.stage;

import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(
    classes = StageTestApplication.class,
    properties = {
      "spring.config.name=model-agent",
      "spring.ai.anthropic.api-key=stubbed",
      "agentlab.model.retry.delay=1ms",
      "agentlab.model.retry.max-delay=1ms"
    })
abstract class StageIntegrationTest {

  protected static final String DEFAULT_MODEL = "claude-opus-5-5";
  protected static final String FALLBACK_MODEL = "claude-sonnet-5-5";

  protected final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());

  @Autowired protected StageCaller stages;
  @Autowired private CircuitBreaker modelCircuitBreaker;

  @DynamicPropertySource
  static void stubbedModel(DynamicPropertyRegistry registry) {
    registry.add("spring.ai.anthropic.base-url", SharedWireMock::baseUrl);
  }

  @BeforeEach
  void resetModel() {
    SharedWireMock.server().resetAll();
    modelCircuitBreaker.reset();
  }
}
