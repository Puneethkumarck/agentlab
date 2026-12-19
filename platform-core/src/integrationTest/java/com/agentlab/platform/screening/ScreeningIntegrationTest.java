package com.agentlab.platform.screening;

import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(
    classes = ScreeningTestApplication.class,
    properties = {
      "spring.config.name=screening-agent",
      "spring.ai.anthropic.api-key=stubbed",
      "agentlab.model.retry.delay=1ms",
      "agentlab.model.retry.max-delay=1ms"
    })
abstract class ScreeningIntegrationTest {

  protected static final String PRIMARY = "claude-opus-5-5";
  protected static final String FALLBACK = "claude-sonnet-5-5";
  protected static final String SCREENING = "claude-haiku-5-5";

  protected final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());

  @Autowired protected StageCaller answering;
  @Autowired protected StageCaller screening;
  @Autowired protected ModelPrices prices;
  @Autowired protected CircuitBreaker modelCircuitBreaker;
  @Autowired protected CircuitBreaker screeningCircuitBreaker;
  @Autowired protected InMemorySpanExporter spans;
  @Autowired protected SdkTracerProvider tracerProvider;

  @DynamicPropertySource
  static void stubbedModel(DynamicPropertyRegistry registry) {
    registry.add("spring.ai.anthropic.base-url", SharedWireMock::baseUrl);
  }

  @BeforeEach
  void reset() {
    SharedWireMock.server().resetAll();
    modelCircuitBreaker.reset();
    screeningCircuitBreaker.reset();
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    spans.reset();
  }
}
