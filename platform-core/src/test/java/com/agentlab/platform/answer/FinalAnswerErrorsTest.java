package com.agentlab.platform.answer;

import static com.agentlab.platform.answer.AnswerFixtures.ERRORS;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class FinalAnswerErrorsTest {

  @Test
  void shouldNameEveryProblemWithTheAgentsCodeAndFix() {
    // when
    var error = ERRORS.invalid(List.of("No text", "No link"));

    // then
    assertThat(error)
        .isEqualTo(
            "{\"error\":{\"code\":\"AGL-TST-0108\",\"message\":\"No text; No link\","
                + "\"fix\":\"Link only files you read.\"}}");
  }

  @Test
  void shouldSayThatTheReplyEndedWithoutTheTool() {
    // when
    var error = ERRORS.missing();

    // then
    assertThat(error)
        .isEqualTo(
            "{\"error\":{\"code\":\"AGL-TST-0108\","
                + "\"message\":\"The reply ended without calling final_answer\","
                + "\"fix\":\"Call final_answer.\"}}");
  }
}
