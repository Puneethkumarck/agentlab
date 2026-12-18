package com.agentlab.research.infrastructure.config;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agentlab.platform.advisor.ModelUnavailableException;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.ResearchIntegrationTest;
import com.agentlab.research.infrastructure.engine.ModelOptionsFactory;
import com.agentlab.research.test.stubs.chat.ChatEndpointStubs;

import com.openai.errors.OpenAIServiceException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@ActiveProfiles("nvidia")
@AutoConfigureMockMvc
@TestPropertySource(properties = {"CHAT_MODEL=openai", "NVIDIA_API_KEY=nvidia-test-key"})
class NvidiaProviderIntegrationTest extends ResearchIntegrationTest {

  private static final String CHAT_PATH = "/v1/chat/completions";
  private final ChatEndpointStubs chat =
      new ChatEndpointStubs(
          SharedWireMock.server(), CHAT_PATH, "{\"error\":{\"message\":\"unavailable\"}}");
  private static final String PRIMARY = "qwen/qwen4-35b-a3b";
  private static final String FALLBACK = "nvidia/nemotron-3.5-lightning-30b-a3b";
  private static final int ATTEMPTS = 4;
  private static final JsonMapper JSON = new JsonMapper();

  @Autowired private ChatModel chatModel;
  @Autowired private ChatClient researchChatClient;
  @Autowired private ModelOptionsFactory options;
  @Autowired private CircuitBreaker modelCircuitBreaker;
  @Autowired private MockMvc mvc;

  @DynamicPropertySource
  static void nvidia(DynamicPropertyRegistry registry) {
    registry.add("spring.ai.openai.base-url", () -> SharedWireMock.baseUrl() + "/v1");
  }

  @BeforeEach
  void reset() {
    SharedWireMock.server().resetAll();
    modelCircuitBreaker.reset();
  }

  @Test
  void shouldUseOpenAiCompatibleModelWithNvidiaPinnedModelWhenProfileIsActive() {
    // given
    var expected = ToolCallingChatOptions.builder().model(PRIMARY).maxTokens(8192).build();

    // when
    var researchOptions = options.forResearch().build();

    // then
    assertThat(chatModel).isInstanceOf(OpenAiChatModel.class);
    assertThat(researchOptions).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void shouldSendNvidiaKeyToNvidia() {
    // given
    chat.stubFailure(503);

    // when/then
    assertThatThrownBy(() ->
            researchChatClient
                .prompt()
                .user("question")
                .options(options.forResearch())
                .call()
                .content())
        .isInstanceOf(ModelUnavailableException.class);
    assertThat(
            SharedWireMock.server()
                .findAll(
                    postRequestedFor(urlPathEqualTo(CHAT_PATH))
                        .withHeader("Authorization", equalTo("Bearer nvidia-test-key"))))
        .hasSize(2 * ATTEMPTS);
  }

  @Test
  void shouldSendPinnedModelAndMaxTokensWithoutSamplingParameters() {
    // given
    chat.stubFailure(503);

    // when/then
    assertThatThrownBy(() ->
            researchChatClient
                .prompt()
                .user("question")
                .options(options.forResearch())
                .call()
                .content())
        .isInstanceOf(ModelUnavailableException.class);
    assertThat(
            SharedWireMock.server()
                .findAll(
                    postRequestedFor(urlPathEqualTo(CHAT_PATH))
                        .withRequestBody(matchingJsonPath("$.model", equalTo(PRIMARY)))))
        .hasSize(ATTEMPTS)
        .allSatisfy(request -> {
          var body = JSON.readTree(request.getBodyAsString());
          assertThat(body.get("max_tokens").asInt()).isEqualTo(8192);
          assertThat(body.has("temperature")).isFalse();
          assertThat(body.has("top_p")).isFalse();
          assertThat(body.has("top_k")).isFalse();
        });
  }

  @Test
  void shouldBeReadyOnNvidia() throws Exception {
    // when
    var response = mvc.perform(get("/actuator/health/readiness"));

    // then
    response.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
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
    assertThat(chat.requestsFor(PRIMARY)).isEqualTo(ATTEMPTS);
    assertThat(chat.requestsFor(FALLBACK)).isEqualTo(ATTEMPTS);
  }

  @ParameterizedTest
  @ValueSource(ints = {400, 404})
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
        .isInstanceOf(OpenAIServiceException.class);
    assertThat(chat.requestsFor(PRIMARY)).isEqualTo(1);
    assertThat(chat.requestsFor(FALLBACK)).isZero();
  }
}
