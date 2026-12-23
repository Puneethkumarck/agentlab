package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.ApiErrorFixtures.apiError;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.api.model.ApiError;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.config.TestProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

@ExtendWith(OutputCaptureExtension.class)
class EarlyReadBusinessTest extends BusinessTest {

  private static final ApiError TOO_EARLY =
      apiError(
          "AGL-REG-0203",
          "Service Unavailable",
          "The laws are still being loaded; try again shortly",
          null);

  private final List<ResponseEntity<ApiError>> early = new ArrayList<>();
  private final Consumer<OtherVariant> searchAndList =
      starting -> {
        early.add(starting.refusedSearch("lantern"));
        early.add(starting.refusedActs());
      };

  private TestDatabase database;

  EarlyReadBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void takeAnEmptyDatabase() {
    database = SharedPostgres.newDatabase();
  }

  @Test
  void shouldRefuseToReadUntilTheLawsAreStored(CapturedOutput output) {
    // when
    OtherVariant.startOn(database, "graph", searchAndList).close();

    // then
    assertThat(early)
        .hasSize(2)
        .allSatisfy(response -> {
          assertThat(response.getStatusCode().value()).isEqualTo(503);
          assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("5");
          assertThat(response.getBody()).isEqualTo(TOO_EARLY);
        });
    assertThat(output)
        .contains("Refused request: The laws are still being loaded")
        .doesNotContain("Internal failure");
  }

  @Test
  void shouldRefuseToReadWhileOtherActsAreBeingReplaced() {
    // given
    OtherVariant.startOn(database, "graph", "--" + TestProperties.TWO_MADE_UP_ACTS).close();

    // when
    OtherVariant.startOn(database, "graph", searchAndList).close();

    // then
    assertThat(early).extracting(ResponseEntity::getBody).containsExactly(TOO_EARLY, TOO_EARLY);
  }

  @Test
  void shouldSearchOnceTheLawsAreStored() {
    // given
    try (var agent = OtherVariant.startOn(database, "graph", searchAndList)) {

      // when
      var response = agent.searchFor("lantern");

      // then
      assertThat(response.results()).isNotEmpty();
    }
  }

  @Test
  void shouldListTheActsOnceTheyAreStored() {
    // given
    try (var agent = OtherVariant.startOn(database, "graph", searchAndList)) {

      // when
      var response = agent.acts();

      // then
      assertThat(response.acts()).hasSize(1);
    }
  }

  @Test
  void shouldNotTellABlankSearchToTryAgain() {
    // when
    OtherVariant.startOn(database, "graph", starting -> early.add(starting.refusedSearch(" ")))
        .close();

    // then
    assertThat(early)
        .singleElement()
        .satisfies(response -> {
          assertThat(response.getStatusCode().value()).isEqualTo(400);
          assertThat(response.getBody().code()).isEqualTo("AGL-REG-0003");
        });
  }
}
