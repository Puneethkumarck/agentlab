package com.agentlab.coach.application.controller;

import static com.agentlab.coach.test.fixtures.ApiErrorFixtures.apiError;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.application.config.ApiProperties;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

class CoachExceptionHandlerTest {

  private final CoachExceptionHandler handler =
      new CoachExceptionHandler(
          new ApiProperties(
              "https://github.com/Puneethkumarck/agentlab/blob/main/agents/coach/ERRORS.md"));

  @Test
  void shouldAnswerAnInternalErrorWithoutItsCause() {
    // given
    var expected =
        ResponseEntity.internalServerError()
            .contentType(MediaType.APPLICATION_JSON)
            .body(apiError("AGL-COA-0004", "Internal Server Error"));

    // when
    var response = handler.anyOther(new IllegalStateException("a detail of the inside"));

    // then
    assertThat(response).isEqualTo(expected);
  }
}
