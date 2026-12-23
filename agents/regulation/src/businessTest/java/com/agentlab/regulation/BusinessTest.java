package com.agentlab.regulation;

import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.api.model.ActsResponse;
import com.agentlab.regulation.api.model.ApiError;
import com.agentlab.regulation.api.model.AskQuestionRequest;
import com.agentlab.regulation.api.model.QuestionResponse;
import com.agentlab.regulation.api.model.SearchRequest;
import com.agentlab.regulation.api.model.SearchResponse;
import com.agentlab.regulation.test.config.TestProperties;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

@SpringBootTest(
    webEnvironment = WebEnvironment.RANDOM_PORT,
    properties = TestProperties.MADE_UP_ACT)
@ActiveProfiles("test")
abstract class BusinessTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  protected final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());
  private final RestClient client;
  private final int port;

  @Autowired private CircuitBreaker modelCircuitBreaker;

  protected BusinessTest(int port) {
    this.port = port;
    this.client =
        RestClient.builder()
            .baseUrl("http://localhost:" + port)
            .defaultStatusHandler(status -> true, (request, response) -> {})
            .build();
  }

  @DynamicPropertySource
  static void settings(DynamicPropertyRegistry registry) {
    TestProperties.register(registry);
    TestProperties.registerModel(registry);
  }

  @BeforeEach
  void forgetEarlierModelCalls() {
    SharedWireMock.server().resetAll();
    modelCircuitBreaker.reset();
  }

  protected QuestionResponse ask(String question, String... acts) {
    return post("/v1/questions", new AskQuestionRequest(question, List.of(acts), null))
        .body(QuestionResponse.class);
  }

  protected ResponseEntity<ApiError> refusedQuestion(String question, String... acts) {
    return post("/v1/questions", new AskQuestionRequest(question, List.of(acts), null))
        .toEntity(ApiError.class);
  }

  protected ResponseEntity<ApiError> refusedSavedRun(String savedRunId) {
    return post("/v1/questions", new AskQuestionRequest("Why?", List.of(), savedRunId))
        .toEntity(ApiError.class);
  }

  protected <T> T toolResult(int request, Class<T> type) {
    return JSON.treeToValue(toolResult(request), type);
  }

  protected JsonNode toolResult(int request) {
    var messages = anthropic.messageRequests().get(request).get("messages");
    var results = messages.get(messages.size() - 1).get("content");
    return JSON.readTree(Fence.unwrap(results.get(results.size() - 1).get("content").asString()));
  }

  protected ActsResponse acts() {
    return client.get().uri("/v1/acts").retrieve().body(ActsResponse.class);
  }

  protected SearchResponse search(SearchRequest request) {
    return post("/v1/searches", request).body(SearchResponse.class);
  }

  protected ResponseEntity<ApiError> refusedSearch(Object request) {
    return post("/v1/searches", request).toEntity(ApiError.class);
  }

  private RestClient.ResponseSpec post(String path, Object request) {
    return client.post().uri(path).contentType(MediaType.APPLICATION_JSON).body(request).retrieve();
  }

  protected ResponseEntity<ApiError> refused(HttpMethod method, String path) {
    return client.method(method).uri(path).retrieve().toEntity(ApiError.class);
  }

  protected ResponseEntity<String> reply(HttpMethod method, String path) {
    return client.method(method).uri(path).retrieve().toEntity(String.class);
  }

  protected ResponseEntity<String> sendQuestion(MediaType type, String body) {
    return client
        .post()
        .uri("/v1/questions")
        .header(HttpHeaders.CONTENT_TYPE, type.toString())
        .body(body.getBytes(StandardCharsets.UTF_8))
        .retrieve()
        .toEntity(String.class);
  }

  protected HttpResponse<String> mayAskFrom(String site) throws Exception {
    return sendAsABrowser(
        "/v1/questions",
        HttpRequest.newBuilder()
            .method("OPTIONS", BodyPublishers.noBody())
            .header(HttpHeaders.ORIGIN, site)
            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type"));
  }

  protected int sendWithoutContentType(String path, String body) throws Exception {
    return sendAsABrowser(path, HttpRequest.newBuilder().POST(BodyPublishers.ofString(body)))
        .statusCode();
  }

  private HttpResponse<String> sendAsABrowser(String path, HttpRequest.Builder request)
      throws Exception {
    try (var http = HttpClient.newHttpClient()) {
      return http.send(
          request.uri(URI.create("http://localhost:" + port + path)).build(),
          BodyHandlers.ofString());
    }
  }
}
