package com.agentlab.research.infrastructure.config;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.advisor.ModelUnavailableException;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.ResearchIntegrationTest;
import com.agentlab.research.infrastructure.engine.ModelOptionsFactory;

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
    failChat(status);

    // when/then
    assertThatThrownBy(this::ask).isInstanceOf(ModelUnavailableException.class);
    assertThat(requestsFor("qwen3:8b")).isEqualTo(ATTEMPTS);
    assertThat(requestsFor("qwen3:4b")).isEqualTo(ATTEMPTS);
  }

  @ParameterizedTest
  @ValueSource(ints = {400, 404, 408})
  void shouldNeitherRetryNorFallBackOnClientError(int status) {
    // given
    failChat(status);

    // when/then
    assertThatThrownBy(this::ask).isInstanceOf(NonTransientAiException.class);
    assertThat(requestsFor("qwen3:8b")).isEqualTo(1);
    assertThat(requestsFor("qwen3:4b")).isZero();
  }

  private void ask() {
    researchChatClient.prompt().user("question").options(options.forResearch()).call().content();
  }

  private static void failChat(int status) {
    SharedWireMock.server()
        .stubFor(
            post(urlPathEqualTo(CHAT_PATH))
                .willReturn(
                    aResponse()
                        .withStatus(status)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"unavailable\"}")));
  }

  private static int requestsFor(String model) {
    return SharedWireMock.server()
        .findAll(
            postRequestedFor(urlPathEqualTo(CHAT_PATH))
                .withRequestBody(matchingJsonPath("$.model", equalTo(model))))
        .size();
  }
}
