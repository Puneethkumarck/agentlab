package com.agentlab.coach;

import com.agentlab.coach.api.model.ApiError;
import com.agentlab.coach.test.config.TestProperties;

import tools.jackson.databind.json.JsonMapper;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class BusinessTest {

  private static final JsonMapper JSON = new JsonMapper();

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

  protected String body(String path) {
    return client.get().uri(path).retrieve().body(String.class);
  }

  protected ResponseEntity<ApiError> refused(HttpMethod method, String path) {
    return client.method(method).uri(path).retrieve().toEntity(ApiError.class);
  }

  protected ResponseEntity<ApiError> refusedAccepting(MediaType accepted, String path) {
    return client
        .get()
        .uri(path)
        .accept(accepted)
        .exchange((request, response) ->
            ResponseEntity.status(response.getStatusCode())
                .body(JSON.readValue(response.getBody(), ApiError.class)));
  }
}
