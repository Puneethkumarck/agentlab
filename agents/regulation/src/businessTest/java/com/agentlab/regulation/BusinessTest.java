package com.agentlab.regulation;

import com.agentlab.regulation.api.model.ActsResponse;
import com.agentlab.regulation.api.model.ApiError;
import com.agentlab.regulation.api.model.SearchRequest;
import com.agentlab.regulation.api.model.SearchResponse;
import com.agentlab.regulation.test.config.TestProperties;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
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

  private final RestClient client;

  protected BusinessTest(int port) {
    this.client =
        RestClient.builder()
            .baseUrl("http://localhost:" + port)
            .defaultStatusHandler(status -> true, (request, response) -> {})
            .build();
  }

  @DynamicPropertySource
  static void settings(DynamicPropertyRegistry registry) {
    TestProperties.register(registry);
  }

  protected ActsResponse acts() {
    return client.get().uri("/v1/acts").retrieve().body(ActsResponse.class);
  }

  protected SearchResponse search(SearchRequest request) {
    return post(request).body(SearchResponse.class);
  }

  protected ResponseEntity<ApiError> refusedSearch(Object request) {
    return post(request).toEntity(ApiError.class);
  }

  private RestClient.ResponseSpec post(Object request) {
    return client
        .post()
        .uri("/v1/searches")
        .contentType(MediaType.APPLICATION_JSON)
        .body(request)
        .retrieve();
  }

  protected ResponseEntity<ApiError> refused(HttpMethod method, String path) {
    return client.method(method).uri(path).retrieve().toEntity(ApiError.class);
  }
}
