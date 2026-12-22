package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.ASK_WIND;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.SendTurnRequest;
import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.coach.test.config.CoachClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;

class SessionsBusinessTest extends BusinessTest {

  SessionsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldReadAnOpenSessionWithoutTurns() {
    // given
    var opened = coach.open(learner);
    var expected =
        SessionResponse.builder()
            .id(opened.id())
            .learner(learner)
            .openedAt(opened.openedAt())
            .turns(List.of())
            .build();

    // when
    var read = coach.read(opened);

    // then
    assertThat(read).isEqualTo(expected).isEqualTo(opened);
  }

  @Test
  void shouldReadAClosedSessionAsItWasClosed() {
    // given
    var opened = coach.open(learner);
    var closed = coach.close(opened);

    // when
    var read = coach.read(opened);

    // then
    assertThat(closed.closedAt()).isNotNull();
    assertThat(read)
        .isEqualTo(closed)
        .isEqualTo(opened.toBuilder().closedAt(closed.closedAt()).build());
  }

  @Test
  void shouldNameTheOpenSessionWhenALearnerOpensAnother() {
    // given
    var open = coach.open(learner);

    // when
    var response = refused(HttpMethod.POST, "/v1/learners/" + learner + "/sessions");

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(409);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-COA-0202",
                "Conflict",
                "The learner has an open session; go on with it or close it",
                Map.of("openSession", List.of(open.id().toString()))));
  }

  @Test
  void shouldAnswerForAnotherLearnersSessionAsForOneThatDoesNotExist() {
    // given
    var theirs = coach.open(learner).toBuilder().learner("somebody-else").build();
    var expected =
        apiError("AGL-COA-0201", "Not Found", "The learner has no session " + theirs.id(), null);

    // when
    var responses =
        List.of(
            refused(HttpMethod.GET, CoachClient.path(theirs)),
            refused(HttpMethod.POST, CoachClient.path(theirs) + "/close"),
            coach.refusedTurn(theirs, ASK_WIND));

    // then
    assertThat(responses)
        .allSatisfy(response -> {
          assertThat(response.getStatusCode().value()).isEqualTo(404);
          assertThat(response.getBody()).isEqualTo(expected);
        });
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldNotFindASessionThatWasNeverOpened() {
    // when
    var response = refused(HttpMethod.GET, CoachClient.path(learner, new UUID(0, 1)));

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(404);
  }

  @Test
  void shouldRefuseATurnInAClosedSession() {
    // given
    var session = coach.close(coach.open(learner));

    // when
    var response = coach.refusedTurn(session, ASK_WIND);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(409);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-COA-0203",
                "Conflict",
                "The session %s is closed; open another one".formatted(session.id()),
                null));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"Ada", "ada_l", "-ada"})
  void shouldRefuseANameThatIsNoLearners(String name) {
    // when
    var response = refused(HttpMethod.POST, "/v1/learners/" + name + "/sessions");

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-COA-0003",
                "Bad Request",
                "Request validation failed",
                Map.of(
                    "learner",
                    List.of(
                        "must be 1 to 64 lower-case letters, digits and hyphens, and not start"
                            + " with a hyphen"))));
  }

  @Test
  void shouldRefuseASessionIdThatIsNoUuid() {
    // when
    var response = refused(HttpMethod.GET, "/v1/learners/ada/sessions/first");

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-COA-0003",
                "Bad Request",
                "Request validation failed",
                Map.of("id", List.of("is malformed"))));
  }

  @ParameterizedTest
  @CsvSource({
    "0, 0, message, must not be blank",
    "2001, 0, message, size must be between 0 and 2000",
    "1, 12001, material, size must be between 0 and 12000"
  })
  void shouldRefuseABlankOrOversizedTurnBeforeAnyModelCall(
      int message, int material, String field, String reason) {
    // given
    var session = coach.open(learner);

    // when
    var response =
        coach.refusedTurn(session, new SendTurnRequest("a".repeat(message), "a".repeat(material)));

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-COA-0003",
                "Bad Request",
                "Request validation failed",
                Map.of(field, List.of(reason))));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldRefuseTextThatCannotBeStored() {
    // given
    var session = coach.open(learner);

    // when
    var response = coach.refusedTurn(session, "wind\0");

    // then
    assertThat(response.getBody().details().errors())
        .isEqualTo(Map.of("message", List.of("must not contain a NUL character")));
  }

  @Test
  void shouldRefuseATurnWithoutABody() {
    // given
    var session = coach.open(learner);

    // when
    var response = refused(HttpMethod.POST, CoachClient.path(session) + "/turns");

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody())
        .isEqualTo(apiError("AGL-COA-0003", "Bad Request", "Malformed request body", null));
  }
}
