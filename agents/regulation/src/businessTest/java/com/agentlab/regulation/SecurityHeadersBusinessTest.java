package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.agentlab.regulation.test.web.SecurityHeaders.assertClosedToOtherSites;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;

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
    "GET,/actuator/metrics,404",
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
  void shouldNotLetAScriptOfAnotherSiteAsk() throws Exception {
    // when
    var response = mayAskFrom("https://example.org");

    // then
    assertThat(response.headers().map().keySet())
        .noneMatch(name -> name.toLowerCase(Locale.ROOT).startsWith("access-control-allow"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"/v1/questions", "/v1/searches"})
  void shouldRefuseABodyWithoutAContentType(String path) throws Exception {
    // when
    var status = sendWithoutContentType(path, QUESTION);

    // then
    assertThat(status).isEqualTo(415);
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldCloseAnAnswerToOtherSites() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(1)(a)"), claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var response = sendQuestion(MediaType.APPLICATION_JSON, QUESTION);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertClosedToOtherSites(response);
  }

  @Test
  void shouldTellItsHealthAsBefore() {
    // when
    var response = reply(HttpMethod.GET, "/actuator/health/readiness");

    // then
    assertThat(response.getBody()).isEqualTo("{\"status\":\"UP\"}");
  }
}
