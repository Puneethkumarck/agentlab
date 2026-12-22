package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.ApiErrorFixtures.apiError;
import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

class ConceptsBusinessTest extends BusinessTest {

  private static final JsonMapper JSON = new JsonMapper();

  ConceptsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldListTheConceptsAndNothingOfTheirAnswers() {
    // given
    var expected =
        """
        {"course": "Flying a kite", "concepts": [
          {"id": "wind", "title": "Reading the wind", "needs": [], "questions": 2},
          {"id": "launch", "title": "Launching", "needs": ["wind"], "questions": 1}]}
        """;

    // when
    var body = body("/v1/concepts");

    // then
    assertThat(JSON.readTree(body)).isEqualTo(JSON.readTree(expected));
  }

  @Test
  void shouldGiveAConceptsNoteAndNothingOfItsAnswers() {
    // given
    var expected =
        """
        {"id": "launch", "title": "Launching", "needs": ["wind"],
         "note": "Stand with your back to the wind and let the line out slowly."}
        """;

    // when
    var body = body("/v1/concepts/launch");

    // then
    assertThat(JSON.readTree(body)).isEqualTo(JSON.readTree(expected));
  }

  @Test
  void shouldAnswerInJsonWhenTheCallerAcceptsNone() {
    // when
    var response = refusedAccepting(MediaType.TEXT_PLAIN, "/v1/concepts");

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(406);
    assertThat(response.getBody()).isEqualTo(apiError("AGL-COA-0003", "Not Acceptable"));
  }

  @ParameterizedTest
  @CsvSource({
    "GET,/v1/concepts/sails,404,AGL-COA-0200,Not Found",
    "DELETE,/v1/concepts,405,AGL-COA-0003,Method Not Allowed",
    "GET,/v1/nothing,404,AGL-COA-0003,Not Found"
  })
  void shouldAnswerAWrongRequestWithItsErrorCode(
      String method, String path, int status, String code, String reason) {
    // when
    var response = refused(HttpMethod.valueOf(method), path);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(status);
    assertThat(response.getBody()).isEqualTo(apiError(code, reason));
  }
}
