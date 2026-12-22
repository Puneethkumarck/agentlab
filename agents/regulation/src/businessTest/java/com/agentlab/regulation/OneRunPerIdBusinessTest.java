package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.TEST_CITED;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.answered;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static java.util.concurrent.CompletableFuture.supplyAsync;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.config.SavedRunRows;

import java.time.Duration;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class OneRunPerIdBusinessTest extends BusinessTest {

  private static final Duration SLOW = Duration.ofSeconds(1);

  private static OtherVariant agent;
  private static OtherVariant otherInstance;
  private static SavedRunRows rows;

  OneRunPerIdBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeAll
  static void startTwoInstances() {
    var database = SharedPostgres.newDatabase();
    agent = OtherVariant.startOn(database, "langgraph");
    otherInstance = OtherVariant.startOn(database, "langgraph");
    rows = new SavedRunRows(database);
  }

  @AfterAll
  static void stopThem() {
    agent.close();
    otherInstance.close();
  }

  @Test
  void shouldRunOnlyOneOfTwoRequestsWithOneId() {
    // given
    anthropic.stubSlowConversation(SLOW, notFound("toolu_1", "the fee"));
    var first = supplyAsync(() -> agent.ask(QUESTION, "twice"));
    anthropic.awaitRequests(1);

    // when
    var second = otherInstance.refused(QUESTION, "twice");

    // then
    assertThat(second.getStatusCode().value()).isEqualTo(409);
    assertThat(second.getBody())
        .isEqualTo(
            apiError(
                "AGL-REG-0202",
                "Conflict",
                "A run with this savedRunId is still going; send it again once that run has ended",
                null));
    assertThat(first.join().outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(rows.stepsOf("twice")).containsExactly("__START__", "ask", "look-up");
  }

  @Test
  void shouldAnswerOneQuestionTwiceAtOnceUnderDifferentIds() {
    // given
    anthropic.stubSlowConversation(
        SLOW,
        notFound("toolu_1", "the fee"),
        notFound("toolu_2", "the fee"),
        notFound("toolu_3", "the fee"));
    var first = supplyAsync(() -> agent.ask(QUESTION));
    var second = supplyAsync(() -> agent.ask(QUESTION));

    // when
    var third = agent.ask(QUESTION, "third");

    // then
    assertThat(third.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(first.join().outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(second.join().outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(anthropic.messageRequests()).hasSize(3);
  }

  @ParameterizedTest
  @CsvSource({"3600, 409", "-1, 200"})
  void shouldFreeTheIdOfADeadProcessOnceItsLeaseHasRunOut(int secondsLeft, int status) {
    // given
    var id = "dead" + secondsLeft;
    anthropic.stubFailure(500);
    anthropic.stubConversation(read("toolu_1", "lantern:3(1)(a)"));
    agent.refused(QUESTION, id);
    rows.leaveHeld(id, secondsLeft);
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var response = otherInstance.refused(QUESTION, id);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(status);
    assertThat(anthropic.messageRequests()).hasSize(status == 200 ? 1 : 0);
  }

  @Test
  void shouldSaveNothingMoreOfARunWhoseIdWasTakenOver() {
    // given
    anthropic.stubSlowConversation(
        SLOW,
        read("toolu_1", "lantern:1"),
        read("toolu_2", "lantern:3(1)(a)"),
        claims("toolu_3", "lantern:3(1)(a)"));
    var slow = supplyAsync(() -> agent.refused(QUESTION, "taken-over"));
    anthropic.awaitRequests(1);
    rows.letTheLeaseRunOut("taken-over");

    // when
    var response = otherInstance.ask(QUESTION, "taken-over");

    // then
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
    assertThat(slow.join().getStatusCode().value()).isEqualTo(409);
    assertThat(slow.join().getBody().code()).isEqualTo("AGL-REG-0202");
    assertThat(anthropic.messageRequests()).hasSize(3);
    assertThat(anthropic.messageRequests().getLast().get("messages").toString())
        .contains("toolu_2")
        .doesNotContain("toolu_1");
    assertThat(rows.stepsOf("taken-over"))
        .containsExactly("__START__", "ask", "look-up", "ask", "look-up");
  }
}
