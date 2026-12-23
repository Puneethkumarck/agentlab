package com.agentlab.regulation;

import static com.agentlab.regulation.test.web.SecurityHeaders.assertClosedToOtherSites;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

class SecurityHeadersBusinessTest extends BusinessTest {

  private static final String QUESTION = "{\"question\":\"How many lanterns?\",\"acts\":[]}";

  private final RestClient browser;

  SecurityHeadersBusinessTest(@LocalServerPort int port) {
    super(port);
    this.browser =
        RestClient.builder()
            .baseUrl("http://localhost:" + port)
            .defaultStatusHandler(status -> true, (request, response) -> {})
            .build();
  }

  @ParameterizedTest
  @CsvSource({
    "GET,/v1/acts,200",
    "GET,/actuator/health,200",
    "GET,/actuator/health/readiness,200",
    "GET,/v1/nothing,404",
    "GET,/actuator/nothing,404",
    "DELETE,/v1/acts,405"
  })
  void shouldCloseEveryReplyToOtherSites(String method, String path, int status) {
    // when
    var response =
        browser.method(HttpMethod.valueOf(method)).uri(path).retrieve().toEntity(String.class);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(status);
    assertClosedToOtherSites(response);
  }

  @ParameterizedTest
  @CsvSource({"'{\"question\":\" \"}',400", "'not JSON',400"})
  void shouldCloseARefusalToOtherSites(String body, int status) {
    // when
    var response = send(MediaType.APPLICATION_JSON, body);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(status);
    assertClosedToOtherSites(response);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "text/plain",
        "application/x-www-form-urlencoded",
        "multipart/form-data;boundary=x"
      })
  void shouldRefuseAQuestionThatAFormOfAnotherSiteCouldSend(String contentType) {
    // when
    var response = send(MediaType.parseMediaType(contentType), QUESTION);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(415);
    assertClosedToOtherSites(response);
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldNotLetAScriptOfAnotherSiteAsk() {
    // when
    var response =
        browser
            .options()
            .uri("/v1/questions")
            .header(HttpHeaders.ORIGIN, "https://example.org")
            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type")
            .retrieve()
            .toEntity(String.class);

    // then
    assertThat(response.getHeaders().getAccessControlAllowOrigin()).isNull();
    assertClosedToOtherSites(response);
  }

  private ResponseEntity<String> send(MediaType type, String body) {
    return browser
        .post()
        .uri("/v1/questions")
        .header(HttpHeaders.CONTENT_TYPE, type.toString())
        .body(body.getBytes(UTF_8))
        .retrieve()
        .toEntity(String.class);
  }
}
