package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.ASK_WIND;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.WIND_REPLY;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.answered;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.ended;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.inOneReply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.messagesOf;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.notFound;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.read;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.stored;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.ReplyResponse;
import com.agentlab.coach.api.model.TurnResponse;
import com.agentlab.coach.test.config.CoachClient;
import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;

class TurnsBusinessTest extends BusinessTest {

  TurnsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldStoreTwoTurnsInOrderWithTheirConcepts() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "wind"),
        reply("toolu_2", WIND_REPLY, "wind"),
        read("toolu_3", "launch"),
        reply("toolu_4", "Then turn your back to it.", "launch", "wind"));
    var session = coach.open(learner);
    var first = coach.send(session, ASK_WIND);

    // when
    var second = coach.send(session, "And then?");

    // then
    assertThat(first).isEqualTo(answered(first.runId(), WIND_REPLY, "wind"));
    assertThat(second)
        .isEqualTo(answered(second.runId(), "Then turn your back to it.", "launch", "wind"));
    var turns = coach.read(session).turns();
    assertThat(turns)
        .containsExactly(
            stored(turns.getFirst(), 1, ASK_WIND, first),
            stored(turns.getLast(), 2, "And then?", second));
  }

  @Test
  void shouldKeepTheMaterialApartFromTheMessage() {
    // given
    anthropic.stubConversation(read("toolu_1", "wind"), reply("toolu_2", WIND_REPLY, "wind"));
    var session = coach.open(learner);

    // when
    coach.send(session, "What does this say?", "Leaves tell you a lot.");

    // then
    assertThat(coach.read(session).turns().getFirst())
        .returns("What does this say?", turn -> turn.message())
        .returns("Leaves tell you a lot.", turn -> turn.material());
  }

  @Test
  void shouldGiveTheModelTheNoteOfAConceptWithoutItsQuestions() {
    // given
    anthropic.stubConversation(read("toolu_1", "launch"), reply("toolu_2", "Slowly.", "launch"));

    // when
    coach.send(coach.open(learner), "How do I launch?");

    // then
    assertThat(toolResult(1).toString())
        .isEqualTo(
            "{\"id\":\"launch\",\"title\":\"Launching\",\"needs\":[\"wind\"],\"note\":\"Stand with"
                + " your back to the wind and let the line out slowly.\"}");
  }

  @Test
  void shouldSayItselfThatTheCourseDoesNotCoverAMessageAndStoreTheTurn() {
    // given
    anthropic.stubConversation(notFound("toolu_1", "how to sail a boat"));
    var session = coach.open(learner);

    // when
    var response = coach.send(session, "How do I sail a boat?");

    // then
    assertThat(response)
        .isEqualTo(
            TurnResponse.builder()
                .remembered(List.of())
                .refused(List.of())
                .outcome(RunOutcome.NOT_FOUND)
                .errorCode("AGL-COA-0005")
                .runId(response.runId())
                .reply(
                    new ReplyResponse(
                        "The course does not cover this: how to sail a boat.",
                        List.of(),
                        "how to sail a boat"))
                .build());
    assertThat(messagesOf(coach.read(session))).containsExactly("How do I sail a boat?");
  }

  @Test
  void shouldAnswerAfterReadingWhatItFirstNamedUnread() {
    // given
    anthropic.stubConversation(
        reply("toolu_1", WIND_REPLY, "wind"),
        read("toolu_2", "wind"),
        reply("toolu_3", WIND_REPLY, "wind"));

    // when
    var response = coach.send(coach.open(learner), ASK_WIND);

    // then
    assertThat(response).isEqualTo(answered(response.runId(), WIND_REPLY, "wind"));
    var error = toolResult(1).get("error");
    assertThat(error.get("code").asString()).isEqualTo("AGL-COA-0108");
    assertThat(error.get("message").asString())
        .isEqualTo(
            "concepts names \"wind\", which you did not read before this answer and no earlier"
                + " turn used");
  }

  @Test
  void shouldRefuseAConceptReadInTheSameStepAsTheReply() {
    // given
    anthropic.stubConversation(
        inOneReply(read("toolu_1", "wind"), reply("toolu_2", WIND_REPLY, "wind")),
        reply("toolu_3", WIND_REPLY, "wind"));

    // when
    var response = coach.send(coach.open(learner), ASK_WIND);

    // then
    assertThat(response).isEqualTo(answered(response.runId(), WIND_REPLY, "wind"));
    assertThat(toolResult(1).get("error").get("code").asString()).isEqualTo("AGL-COA-0108");
  }

  @Test
  void shouldNotReturnOrStoreAReplyThatIsStillWrongAfterItsRepair() {
    // given
    anthropic.stubConversation(
        reply("toolu_1", WIND_REPLY, "wind"), reply("toolu_2", WIND_REPLY, "wind"));
    var session = coach.open(learner);

    // when
    var response = coach.send(session, ASK_WIND);

    // then
    assertThat(response)
        .isEqualTo(ended(response.runId(), RunOutcome.INVALID_ANSWER, "AGL-COA-0001"));
    assertThat(coach.read(session)).isEqualTo(session);
  }

  @Test
  void shouldTellTheModelThatAConceptIsNotInTheCourse() {
    // given
    anthropic.stubConversation(read("toolu_1", "sails"), notFound("toolu_2", "sails"));

    // when
    var response = coach.send(coach.open(learner), "What are sails for?");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(toolResult(1).get("error").get("code").asString()).isEqualTo("AGL-COA-0102");
  }

  @Test
  void shouldTellTheModelThatAToolDoesNotExist() {
    // given
    anthropic.stubConversation(
        toolUse("toolu_1", "search_web", "{}"), reply("toolu_2", "I cannot search."));

    // when
    var response = coach.send(coach.open(learner), "Can you search the web?");

    // then
    assertThat(response).isEqualTo(answered(response.runId(), "I cannot search."));
    assertThat(toolResult(1).get("error").get("code").asString()).isEqualTo("AGL-COA-0106");
  }

  @Test
  void shouldRefuseAnotherTurnAnotherSessionAndACloseWhileATurnRuns() {
    // given
    anthropic.stubSlowConversation(Duration.ofSeconds(2), reply("toolu_1", "Hello."));
    var session = coach.open(learner);
    var first = CompletableFuture.supplyAsync(() -> coach.send(session, "Good morning"));
    anthropic.awaitRequests(1);

    // when
    var responses =
        List.of(
            coach.refusedTurn(session, ASK_WIND),
            refused(HttpMethod.POST, "/v1/learners/" + learner + "/sessions"),
            refused(HttpMethod.POST, CoachClient.path(session) + "/close"));

    // then
    var expected =
        apiError(
            "AGL-COA-0204",
            "Conflict",
            "Another turn of the session %s is running; wait for its reply".formatted(session.id()),
            null);
    assertThat(responses)
        .allSatisfy(response -> {
          assertThat(response.getStatusCode().value()).isEqualTo(409);
          assertThat(response.getBody()).isEqualTo(expected);
        });
    assertThat(first.join().outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(coach.read(session).closedAt()).isNull();
    assertThat(messagesOf(coach.read(session))).containsExactly("Good morning");
  }
}
