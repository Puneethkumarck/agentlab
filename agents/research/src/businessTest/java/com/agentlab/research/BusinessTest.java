package com.agentlab.research;

import static com.agentlab.research.test.fixtures.ToolResultFixtures.unfenced;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.platform.tool.ToolError;
import com.agentlab.research.api.model.ApiError;
import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.test.config.FixedClockConfiguration;
import com.agentlab.research.test.config.WireMockProperties;
import com.agentlab.research.test.fixtures.ResearchResponseFixtures.Reply;
import com.agentlab.research.test.stubs.frankfurter.FrankfurterStubs;
import com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs;
import com.agentlab.research.test.stubs.wikipedia.WikipediaStubs;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(FixedClockConfiguration.class)
abstract class BusinessTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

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

  protected ResearchResponse ask(String question) {
    return client
        .post()
        .uri("/v1/questions")
        .body(new AskQuestionRequest(question))
        .retrieve()
        .body(ResearchResponse.class);
  }

  protected Reply exchange(String question) {
    return client
        .post()
        .uri("/v1/questions")
        .body(new AskQuestionRequest(question))
        .exchange((request, reply) -> {
          var status = reply.getStatusCode().value();
          return status == HttpStatus.OK.value()
              ? new Reply(status, reply.bodyTo(ResearchResponse.class), null)
              : new Reply(status, null, reply.bodyTo(ApiError.class));
        });
  }

  protected String toolResultText(int request) {
    var messages = anthropic.messageRequests().get(request).get("messages");
    return messages.get(messages.size() - 1).get("content").get(0).get("content").asString();
  }

  protected <T> T toolResult(int request, Class<T> type) {
    return JSON.readValue(unfenced(toolResultText(request)), type);
  }

  protected ToolError lastToolResult() {
    assertThat(anthropic.messageRequests()).hasSize(2);
    return toolResult(1, ToolError.class);
  }
}
