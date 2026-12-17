package com.agentlab.research;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.api.model.ApiError;
import com.agentlab.research.api.model.AskQuestionRequest;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;

class ModelFailureBusinessTest extends BusinessTest {

  ModelFailureBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerSanitisedServerErrorWhenModelProviderFails() {
    // given
    anthropic.stubFailure(500);

    // when
    var response =
        client
            .post()
            .uri("/v1/questions")
            .body(new AskQuestionRequest("What is 100 NOK in EUR today?"))
            .exchange((request, reply) ->
                new Reply(reply.getStatusCode().value(), reply.bodyTo(ApiError.class)));

    // then
    assertThat(response)
        .usingRecursiveComparison()
        .isEqualTo(
            new Reply(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                new ApiError(
                    "AGL-RES-0002",
                    "Internal Server Error",
                    "Internal Server Error",
                    new ApiError.Detail(
                        "https://github.com/Puneethkumarck/agentlab/blob/main/agents/research/ERRORS.md#agl-res-0002",
                        null))));
  }

  private record Reply(int status, ApiError body) {}
}
