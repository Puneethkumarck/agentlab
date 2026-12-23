package com.agentlab.regulation;

import static com.agentlab.regulation.test.web.SecurityHeaders.assertClosedToOtherSites;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

class SecurityHeadersBusinessTest extends BusinessTest {

  private static final String QUESTION = "{\"question\":\"How many lanterns?\",\"acts\":[]}";

  SecurityHeadersBusinessTest(@LocalServerPort int port) {
    super(port);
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
    var response = reply(HttpMethod.valueOf(method), path);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(status);
    assertClosedToOtherSites(response);
  }

  @ParameterizedTest
  @CsvSource({"'{\"question\":\" \"}',400", "'not JSON',400"})
  void shouldCloseARefusalToOtherSites(String body, int status) {
    // when
    var response = sendQuestion(MediaType.APPLICATION_JSON, body);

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
    var response = sendQuestion(MediaType.parseMediaType(contentType), QUESTION);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(415);
    assertClosedToOtherSites(response);
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldNotLetAScriptOfAnotherSiteAsk() {
    // when
    var response = mayAskFrom("https://example.org");

    // then
    assertThat(response.getHeaders().getAccessControlAllowOrigin()).isNull();
    assertClosedToOtherSites(response);
  }
}
