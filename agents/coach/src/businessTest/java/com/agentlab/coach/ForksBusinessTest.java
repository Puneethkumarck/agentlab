package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.TREES;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episodeReply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.answered;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.messagesOf;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.read;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.replies;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.textOf;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.coach.api.model.SessionResponse.ForkPointResponse;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {"coach.turn.compaction.above-tokens=1000", "coach.turn.compaction.turns-kept=1"})
class ForksBusinessTest extends BusinessTest {

  private static final String ARTICLE = "Kites need a steady wind. ".repeat(200);

  ForksBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldCopyTheTurnsUpToTheNamedOneAndLeaveTheFirstSessionItsTurns() {
    // given
    anthropic.stubConversation(replies(3));
    var session = coach.open(learner);
    coach.sendMessages(session, 1, 3);
    var before = coach.read(session);

    // when
    var response = coach.forked(session, 1);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(201);
    var fork = response.getBody();
    assertThat(fork)
        .isEqualTo(
            SessionResponse.builder()
                .id(fork.id())
                .learner(learner)
                .openedAt(fork.openedAt())
                .turns(before.turns().subList(0, 1))
                .forkedFrom(new ForkPointResponse(session.id(), 1))
                .build());
    assertThat(coach.read(session).closedAt()).isNotNull();
    assertThat(coach.read(session))
        .isEqualTo(before.toBuilder().closedAt(coach.read(session).closedAt()).build());
  }

  @Test
  void shouldGoOnFromTheForkWithoutTheTurnsAfterIt() {
    // given
    anthropic.stubConversation(
        read("toolu_0", "wind"),
        reply("toolu_1", "Reply 1.", "wind"),
        reply("toolu_2", "Reply 2."),
        episodeReply("", TREES),
        reply("toolu_3", "Another way.", "wind"));
    var session = coach.open(learner);
    coach.sendMessages(session, 1, 2);
    var fork = coach.fork(session, 1);

    // when
    var next = coach.send(fork, "And differently?");

    // then
    assertThat(next).isEqualTo(answered(next.runId(), "Another way.", "wind"));
    assertThat(textOf(anthropic.messageRequests().getLast()))
        .contains("Message 1.")
        .doesNotContain("Message 2.");
  }

  @Test
  void shouldKeepTwoContinuationsAndAForkOfAForkApart() {
    // given
    anthropic.stubConversation(
        reply("toolu_1", "Reply 1."),
        reply("toolu_2", "Reply 2."),
        episodeReply("", TREES),
        reply("toolu_3", "Reply 3."),
        episodeReply("", TREES),
        reply("toolu_4", "Reply 4."),
        episodeReply("", TREES),
        reply("toolu_5", "Reply 5."));
    var session = coach.open(learner);
    coach.sendMessages(session, 1, 2);
    var first = coach.fork(session, 1);
    coach.send(first, "First way.");
    var second = coach.fork(session, 1);
    coach.send(second, "Second way.");
    var third = coach.fork(second, 2);

    // when
    coach.send(third, "Third way.");

    // then
    assertThat(messagesOf(coach.read(first))).containsExactly("Message 1.", "First way.");
    assertThat(messagesOf(coach.read(second))).containsExactly("Message 1.", "Second way.");
    assertThat(messagesOf(coach.read(third)))
        .containsExactly("Message 1.", "Second way.", "Third way.");
    assertThat(third.forkedFrom()).isEqualTo(new ForkPointResponse(second.id(), 2));
  }

  @Test
  void shouldShowTheModelEveryTurnOfAForkBeforeTheSummary() {
    // given
    var session = aSessionOfThreeTurnsWithASummaryOfTheFirst(ARTICLE);
    var fork = coach.fork(session, 1);
    forgetEarlierModelCalls();
    anthropic.stubConversation(reply("toolu_1", "Hello."));

    // when
    coach.send(fork, "Go on.");

    // then
    assertThat(textOf(anthropic.messageRequests().getLast()))
        .contains("Message 1.", ARTICLE.strip())
        .doesNotContain("up_to_turn");
  }

  @Test
  void shouldShowTheModelTheSummaryInAForkAfterIt() {
    // given
    var session = aSessionOfThreeTurnsWithASummaryOfTheFirst(ARTICLE);
    var fork = coach.fork(session, 3);
    forgetEarlierModelCalls();
    anthropic.stubConversation(reply("toolu_1", "Hello."));

    // when
    coach.send(fork, "Go on.");

    // then
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(textOf(anthropic.messageRequests().getLast()))
        .contains("<summary up_to_turn=\"1\">", "What was said.", "Message 2.", "Message 3.")
        .doesNotContain("Message 1.");
    assertThat(fork.turns().getFirst().material()).isEqualTo(ARTICLE);
  }

  @Test
  void shouldRefuseAForkAfterATurnThatDoesNotExist() {
    // given
    anthropic.stubConversation(reply("toolu_1", "Hello."));
    var session = coach.open(learner);
    coach.send(session, "Message 1.");

    // when
    var response = coach.refusedFork(session, 2);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(404);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-COA-0205",
                "Not Found",
                "The session %s has no turn 2".formatted(session.id()),
                null));
    assertThat(coach.read(session).closedAt()).isNull();
  }

  @Test
  void shouldRefuseAForkAfterATurnNumberBelowOne() {
    // given
    var session = coach.open(learner);

    // when
    var response = coach.refusedFork(session, 0);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-COA-0003",
                "Bad Request",
                "Request validation failed",
                Map.of("afterTurn", List.of("must be greater than 0"))));
  }

  @Test
  void shouldNotForkTheSessionOfAnotherLearner() {
    // given
    var theirs = coach.open(learner).toBuilder().learner("somebody-else").build();

    // when
    var response = coach.refusedFork(theirs, 1);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(404);
    assertThat(response.getBody().code()).isEqualTo("AGL-COA-0201");
  }

  @Test
  void shouldRefuseAForkWhileATurnRuns() {
    // given
    anthropic.stubConversation(reply("toolu_1", "Hello."));
    var session = coach.open(learner);
    coach.send(session, "Message 1.");
    forgetEarlierModelCalls();
    anthropic.stubSlowConversation(Duration.ofSeconds(1), reply("toolu_2", "Reply 2."));
    var running = CompletableFuture.supplyAsync(() -> coach.send(session, "Message 2."));
    anthropic.awaitRequests(1);

    // when
    var response = coach.refusedFork(session, 1);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(409);
    assertThat(response.getBody().code()).isEqualTo("AGL-COA-0204");
    running.join();
    assertThat(messagesOf(coach.read(session))).containsExactly("Message 1.", "Message 2.");
  }
}
