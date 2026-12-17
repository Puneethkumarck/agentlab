package com.agentlab.research;

import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.test.config.FixedClockConfiguration;
import com.agentlab.research.test.config.WireMockProperties;
import com.agentlab.research.test.stubs.frankfurter.FrankfurterStubs;
import com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs;
import com.agentlab.research.test.stubs.wikipedia.WikipediaStubs;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(FixedClockConfiguration.class)
abstract class BusinessTest {

  protected final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());
  protected final FrankfurterStubs frankfurter = new FrankfurterStubs(SharedWireMock.server());
  protected final WikipediaStubs wikipedia = new WikipediaStubs(SharedWireMock.server());
  protected final OpenMeteoStubs openMeteo = new OpenMeteoStubs(SharedWireMock.server());
  protected final RestClient client;

  protected BusinessTest(int port) {
    this.client = RestClient.create("http://localhost:" + port);
  }

  @DynamicPropertySource
  static void wireMock(DynamicPropertyRegistry registry) {
    WireMockProperties.register(registry);
  }

  @Autowired private CacheManager cacheManager;
  @Autowired private CircuitBreaker modelCircuitBreaker;

  @BeforeEach
  void resetWireMockAndCaches() {
    SharedWireMock.server().resetAll();
    modelCircuitBreaker.reset();
    cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
  }
}
