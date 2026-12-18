package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.advisor.ModelUnavailableException;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.ResearchIntegrationTest;
import com.agentlab.research.infrastructure.engine.ModelOptionsFactory;
import com.agentlab.research.test.stubs.chat.ChatEndpointStubs;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "CHAT_MODEL=ollama")
class OllamaResilienceIntegrationTest extends ResearchIntegrationTest {

  private static final String CHAT_PATH = "/api/chat";
  private final ChatEndpointStubs chat =
      new ChatEndpointStubs(SharedWireMock.server(), CHAT_PATH, "{\"error\":\"unavailable\"}");
  private static final int ATTEMPTS = 4;

  @Autowired private ChatClient researchChatClient;
  @Autowired private ModelOptionsFactory options;
  @Autowired private CircuitBreaker modelCircuitBreaker;

  @DynamicPropertySource
  static void ollama(DynamicPropertyRegistry registry) {
    registry.add("spring.ai.ollama.base-url", SharedWireMock::baseUrl);
  }

  @BeforeEach
  void reset() {
    SharedWireMock.server().resetAll();
    modelCircuitBreaker.reset();
  }

  @ParameterizedTest
  @ValueSource(ints = {429, 500, 503})
  void shouldRetryEachModelThreeTimesThenFailAsUnavailable(int status) {
    // given
    chat.stubFailure(status);

    // when/then
    assertThatThrownBy(() ->
            researchChatClient
                .prompt()
                .user("question")
                .options(options.forResearch())
                .call()
                .content())
        .isInstanceOf(ModelUnavailableException.class);
    assertThat(chat.requestsFor("qwen3:8b")).isEqualTo(ATTEMPTS);
    assertThat(chat.requestsFor("qwen3:4b")).isEqualTo(ATTEMPTS);
  }

  @ParameterizedTest
  @ValueSource(ints = {400, 404, 408})
  void shouldNeitherRetryNorFallBackOnClientError(int status) {
    // given
    chat.stubFailure(status);

    // when/then
    assertThatThrownBy(() ->
            researchChatClient
                .prompt()
                .user("question")
                .options(options.forResearch())
                .call()
                .content())
        .isInstanceOf(NonTransientAiException.class);
    assertThat(chat.requestsFor("qwen3:8b")).isEqualTo(1);
    assertThat(chat.requestsFor("qwen3:4b")).isZero();
  }
}
