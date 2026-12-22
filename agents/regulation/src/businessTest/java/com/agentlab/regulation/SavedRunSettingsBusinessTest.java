package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.TEST_CITED;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.answered;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.ended;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.writtenClaims;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.config.SavedRunRows;
import com.agentlab.regulation.test.config.TestProperties;

import java.time.Duration;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class SavedRunSettingsBusinessTest extends BusinessTest {

  private static final Duration TOO_LATE = Duration.ofMillis(1_500);

  private static TestDatabase database;
  private static OtherVariant agent;

  SavedRunSettingsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeAll
  static void startAnAgent() {
    database = SharedPostgres.newDatabase();
    agent = OtherVariant.startOn(database, "langgraph");
  }

  @AfterAll
  static void stopIt() {
    agent.close();
  }

  @Test
  void shouldUseAReplyThatCameAfterTheTimeWasUp() {
    // given
    anthropic.stubSlowConversation(TOO_LATE, read("toolu_1", "lantern:3(1)(a)"));
    var stopped =
        OtherVariant.askOnce(
            database, "langgraph", QUESTION, "late", null, "--regulation.run.timeout=1s");
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var response = agent.ask(QUESTION, "late");

    // then
    assertThat(stopped).isEqualTo(ended(response.runId(), RunOutcome.TIMEOUT, "AGL-REG-0008"));
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(anthropic.messageRequests().getFirst().get("messages").toString())
        .contains("toolu_1");
  }

  @Test
  void shouldGoOnWhenTheTimeWasUpBeforeACall() {
    // given
    var stopped =
        OtherVariant.askOnce(
            database, "langgraph", QUESTION, "no-time", null, "--regulation.run.timeout=1ns");
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(1)(a)"), claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var response = agent.ask(QUESTION, "no-time");

    // then
    assertThat(stopped).isEqualTo(ended(response.runId(), RunOutcome.TIMEOUT, "AGL-REG-0008"));
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
  }

  @ParameterizedTest
  @CsvSource({
    "--regulation.run.max-steps=2, 2, STEP_LIMIT, AGL-REG-0006",
    "--regulation.run.token-budget=1000, 1, BUDGET_EXHAUSTED, AGL-REG-0007"
  })
  void shouldCountWhatWasUsedBeforeTheStop(
      String limit, int steps, RunOutcome outcome, String code) {
    // given
    anthropic.stubFailure(500);
    anthropic.stubConversation(withUsage(read("toolu_1", "lantern:1"), 900, 100));
    agent.refused(QUESTION, "counted-" + steps);
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(read("toolu_2", "lantern:2"), read("toolu_3", "lantern:4"));

    // when
    var response =
        OtherVariant.askOnce(database, "langgraph", QUESTION, "counted-" + steps, null, limit);

    // then
    assertThat(response).isEqualTo(ended(response.runId(), outcome, code));
    assertThat(anthropic.messageRequests()).hasSize(steps - 1);
  }

  @Test
  void shouldStartAnewWithAnotherPrompt() {
    // given
    anthropic.stubFailure(500);
    anthropic.stubConversation(read("toolu_1", "lantern:3(1)(a)"), read("toolu_2", "lantern:1"));
    agent.refused(QUESTION, "changed");
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(
        read("toolu_3", "lantern:3(1)(a)"), claims("toolu_4", "lantern:3(1)(a)"));

    // when
    var response =
        OtherVariant.askOnce(
            database,
            "langgraph",
            QUESTION,
            "changed",
            null,
            "--regulation.prompt.system-versions.graph=v1");

    // then
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
    assertThat(anthropic.messageRequests()).hasSize(2);
    assertThat(anthropic.messageRequests().getFirst().get("messages")).hasSize(1);
    assertThat(new SavedRunRows(database).stepsOf("changed"))
        .containsExactly("__START__", "ask", "look-up", "ask", "look-up");
  }

  @Test
  void shouldStartAnewWhenTheStepsCanNoLongerBeRead() {
    // given
    anthropic.stubFailure(500);
    anthropic.stubConversation(read("toolu_1", "lantern:3(1)(a)"));
    agent.refused(QUESTION, "unreadable");
    new SavedRunRows(database).makeUnreadable("unreadable");
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(
        read("toolu_2", "lantern:3(1)(a)"), claims("toolu_3", "lantern:3(1)(a)"));

    // when
    var response =
        OtherVariant.askOnce(
            database,
            "langgraph",
            QUESTION,
            "unreadable",
            null,
            "--regulation.prompt.system-versions.graph=v1");

    // then
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
  }

  @Test
  void shouldGiveTheSavedOutcomeWhenTheActIsNoLongerHeld() {
    // given
    var other = SharedPostgres.newDatabase();
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    var first =
        OtherVariant.askOnce(
            other, "langgraph", QUESTION, "gone", "bell", "--" + TestProperties.TWO_MADE_UP_ACTS);

    // when
    var second = OtherVariant.askOnce(other, "langgraph", QUESTION, "gone", "bell");

    // then
    assertThat(second).isEqualTo(first);
    assertThat(second.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "search", "one-search"})
  void shouldSaveNothingWithAnotherVariant(String variant) {
    // given
    var other = SharedPostgres.newDatabase();
    anthropic.stubConversation(
        variant.equals("one-search")
            ? writtenClaims("lantern:3(1)(a)")
            : notFound("toolu_1", "the fee"));

    // when
    OtherVariant.askOnce(other, variant, QUESTION, null, null);

    // then
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(new SavedRunRows(other).runs()).isZero();
  }
}
