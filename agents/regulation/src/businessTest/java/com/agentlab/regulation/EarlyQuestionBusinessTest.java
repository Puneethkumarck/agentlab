package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.writtenClaims;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.api.model.ApiError;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.config.SavedRunRows;
import com.agentlab.regulation.test.config.TestProperties;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

@ExtendWith(OutputCaptureExtension.class)
class EarlyQuestionBusinessTest extends BusinessTest {

  private static final ApiError TOO_EARLY =
      apiError(
          "AGL-REG-0203",
          "Service Unavailable",
          "The laws are still being loaded; try again shortly",
          null);

  EarlyQuestionBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "search", "one-search", "langgraph"})
  void shouldRefuseAQuestionUntilTheLawsAreStored(String variant, CapturedOutput output) {
    // given
    var database = SharedPostgres.newDatabase();
    anthropic.stubConversation(
        variant.equals("one-search")
            ? writtenClaims("lantern:3(1)(a)")
            : notFound("toolu_1", "the fee"));
    var early = new AtomicReference<ResponseEntity<ApiError>>();

    // when
    try (var agent =
        OtherVariant.startOn(
            database, variant, starting -> early.set(starting.refused(QUESTION, null)))) {
      var callsBeforeItWasReady = anthropic.messageRequests().size();
      var runsBeforeItWasReady = new SavedRunRows(database).runs();
      var later = agent.ask(QUESTION);

      // then
      assertTooEarly(early.get());
      assertThat(callsBeforeItWasReady).isZero();
      assertThat(runsBeforeItWasReady).isZero();
      assertThat(later.outcome())
          .isEqualTo(variant.equals("one-search") ? RunOutcome.ANSWERED : RunOutcome.NOT_FOUND);
      assertThat(output)
          .contains("Refused request: The laws are still being loaded")
          .doesNotContain("Internal failure");
    }
  }

  @Test
  void shouldRefuseAQuestionWhileOtherActsAreBeingReplaced() {
    // given
    var database = SharedPostgres.newDatabase();
    OtherVariant.startOn(database, "graph", "--" + TestProperties.TWO_MADE_UP_ACTS).close();
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    var early = new AtomicReference<ResponseEntity<ApiError>>();

    // when
    OtherVariant.startOn(
            database, "graph", starting -> early.set(starting.refused(QUESTION, null, "bell")))
        .close();

    // then
    assertTooEarly(early.get());
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldCallACorpusThatWentMissingAnInternalError() {
    // given
    var database = SharedPostgres.newDatabase();
    try (var agent = OtherVariant.startOn(database, "langgraph")) {
      forgetTheCorpusOf(database);

      // when
      var response = agent.refused(QUESTION, null);

      // then
      assertThat(response.getStatusCode().value()).isEqualTo(500);
      assertThat(response.getBody()).isEqualTo(apiError("AGL-REG-0004", "Internal Server Error"));
    }
  }

  private static void assertTooEarly(ResponseEntity<ApiError> response) {
    assertThat(response.getStatusCode().value()).isEqualTo(503);
    assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("5");
    assertThat(response.getBody()).isEqualTo(TOO_EARLY);
  }

  private static void forgetTheCorpusOf(TestDatabase database) {
    JdbcClient.create(
            new DriverManagerDataSource(database.url(), database.username(), database.password()))
        .sql("DELETE FROM regulation.corpus")
        .update();
  }
}
