package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.writtenClaims;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.regulation.api.model.ApiError;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.config.SavedRunRows;
import com.agentlab.regulation.test.config.StoredCorpus;
import com.agentlab.regulation.test.config.TestProperties;

import java.util.concurrent.atomic.AtomicReference;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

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
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    var early = new AtomicReference<ResponseEntity<ApiError>>();

    // when
    OtherVariant.startOn(database, variant, starting -> early.set(starting.refused(QUESTION, null)))
        .close();

    // then
    assertThat(early.get().getStatusCode().value()).isEqualTo(503);
    assertThat(early.get().getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("5");
    assertThat(early.get().getBody()).isEqualTo(TOO_EARLY);
    assertThat(anthropic.messageRequests()).isEmpty();
    assertThat(new SavedRunRows(database).runs()).isZero();
    assertThat(output)
        .contains("Refused request: The laws are still being loaded")
        .doesNotContain("Internal failure");
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "search", "one-search", "langgraph"})
  void shouldAnswerARefusedQuestionOnceTheLawsAreStored(String variant) {
    // given
    anthropic.stubConversation(
        variant.equals("one-search")
            ? writtenClaims("lantern:3(1)(a)")
            : notFound("toolu_1", "the fee"));
    try (var agent =
        OtherVariant.startOn(
            SharedPostgres.newDatabase(), variant, starting -> starting.refused(QUESTION, null))) {

      // when
      var response = agent.ask(QUESTION);

      // then
      assertThat(response.outcome())
          .isEqualTo(variant.equals("one-search") ? RunOutcome.ANSWERED : RunOutcome.NOT_FOUND);
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "search", "one-search", "langgraph"})
  void shouldRefuseAQuestionWhileOtherActsAreBeingReplaced(String variant) {
    // given
    var database = SharedPostgres.newDatabase();
    OtherVariant.startOn(database, variant, "--" + TestProperties.TWO_MADE_UP_ACTS).close();
    anthropic.stubConversation(notFound("toolu_1", "the fee"));
    var early = new AtomicReference<ResponseEntity<ApiError>>();

    // when
    OtherVariant.startOn(
            database, variant, starting -> early.set(starting.refused(QUESTION, null, "bell")))
        .close();

    // then
    assertThat(early.get().getStatusCode().value()).isEqualTo(503);
    assertThat(early.get().getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("5");
    assertThat(early.get().getBody()).isEqualTo(TOO_EARLY);
    assertThat(anthropic.messageRequests()).isEmpty();
    assertThat(new SavedRunRows(database).runs()).isZero();
  }

  @ParameterizedTest
  @CsvSource({"' ',", QUESTION + ", my-run"})
  void shouldNotTellAnInvalidQuestionToTryAgain(String question, @Nullable String savedRunId) {
    // given
    var early = new AtomicReference<ResponseEntity<ApiError>>();

    // when
    OtherVariant.startOn(
            SharedPostgres.newDatabase(),
            "graph",
            starting -> early.set(starting.refused(question, savedRunId)))
        .close();

    // then
    assertThat(early.get().getStatusCode().value()).isEqualTo(400);
    assertThat(early.get().getBody().code()).isEqualTo("AGL-REG-0003");
  }

  @Test
  void shouldCallACorpusThatWentMissingAnInternalError() {
    // given
    var database = SharedPostgres.newDatabase();
    try (var agent = OtherVariant.startOn(database, "langgraph")) {
      StoredCorpus.deleteFrom(database);

      // when
      var response = agent.refused(QUESTION, null);

      // then
      assertThat(response.getStatusCode().value()).isEqualTo(500);
      assertThat(response.getBody()).isEqualTo(apiError("AGL-REG-0004", "Internal Server Error"));
    }
  }
}
