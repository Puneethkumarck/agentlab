package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.TEST_CITED;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.answered;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.config.SavedRunRows;

import java.time.Duration;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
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
    try (var hurried =
        OtherVariant.startOn(database, "langgraph", "--regulation.run.timeout=1s")) {
      anthropic.stubSlowConversation(TOO_LATE, read("toolu_1", "lantern:3(1)(a)"));
      assertThat(hurried.ask(QUESTION, "late").outcome()).isEqualTo(RunOutcome.TIMEOUT);
    }
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(claims("toolu_2", "lantern:3(1)(a)"));

    // when
    var response = agent.ask(QUESTION, "late");

    // then
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(anthropic.messageRequests().getFirst().get("messages").toString())
        .contains("toolu_1");
  }

  @Test
  void shouldCountTheStepsUsedBeforeTheStop() {
    // given
    anthropic.stubFailure(500);
    anthropic.stubConversation(read("toolu_1", "lantern:1"));
    agent.refused(QUESTION, "counted");
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(read("toolu_2", "lantern:2"), read("toolu_3", "lantern:4"));

    // when
    try (var brief = OtherVariant.startOn(database, "langgraph", "--regulation.run.max-steps=2")) {
      assertThat(brief.ask(QUESTION, "counted").outcome()).isEqualTo(RunOutcome.STEP_LIMIT);
    }

    // then
    assertThat(anthropic.messageRequests()).hasSize(1);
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
    try (var changed =
        OtherVariant.startOn(
            database, "langgraph", "--regulation.prompt.system-versions.graph=v1")) {
      assertThat(changed.ask(QUESTION, "changed").outcome()).isEqualTo(RunOutcome.ANSWERED);
    }

    // then
    assertThat(anthropic.messageRequests()).hasSize(2);
    assertThat(anthropic.messageRequests().getFirst().get("messages")).hasSize(1);
    assertThat(new SavedRunRows(database).stepsOf("changed"))
        .containsExactly("__START__", "ask", "look-up", "ask", "look-up");
  }
}
