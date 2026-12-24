package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.LANTERN_AMENDMENT;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.LANTERN_ISLANDS;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.LANTERN_NOTICE;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.api.model.ActResponse;
import com.agentlab.regulation.api.model.NotPresentActResponse;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;

class ActsBusinessTest extends BusinessTest {

  ActsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldListTheActsItHoldsWithJurisdictionAndNotice() {
    // when
    var response = acts();

    // then
    assertThat(response.acts())
        .containsExactly(
            new ActResponse(
                "lantern",
                "Lantern Regulation",
                "Regulation on paper lanterns, made up for tests",
                "TEST-LANTERN",
                LocalDate.parse("2026-01-31"),
                URI.create("https://example.org/lantern"),
                "Made up for tests",
                14,
                LANTERN_ISLANDS,
                LANTERN_NOTICE,
                List.of(LANTERN_AMENDMENT),
                false));
    assertThat(response.notPresent())
        .containsExactly(
            new NotPresentActResponse(
                "chime",
                "Chime Charter",
                "Charter on wind chimes, made up for tests",
                "TEST-CHIME",
                LocalDate.parse("2026-01-31"),
                URI.create("https://example.org/chime"),
                "Made up for tests, personal copy only",
                "Chime Harbour"));
    assertThat(response.notice()).isEqualTo(LANTERN_NOTICE);
  }

  @ParameterizedTest
  @CsvSource({"DELETE,/v1/acts,405,Method Not Allowed", "GET,/v1/nothing,404,Not Found"})
  void shouldAnswerAWrongRequestWithItsErrorCode(
      String method, String path, int status, String reason) {
    // when
    var response = refused(HttpMethod.valueOf(method), path);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(status);
    assertThat(response.getBody()).isEqualTo(apiError("AGL-REG-0003", reason));
  }
}
