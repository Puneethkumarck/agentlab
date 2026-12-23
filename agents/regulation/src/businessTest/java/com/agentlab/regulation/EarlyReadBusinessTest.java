package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.regulation.test.web.SecurityHeaders.assertClosedToOtherSites;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.api.model.ActResponse;
import com.agentlab.regulation.api.model.ApiError;
import com.agentlab.regulation.api.model.SearchRequest;
import com.agentlab.regulation.api.model.SearchResultResponse;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.config.TestProperties;

import java.util.ArrayList;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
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
    // given
    var early = new ArrayList<ResponseEntity<ApiError>>();

    // when
    OtherVariant.startOn(database, "graph", starting -> early.addAll(starting.refusedReads()))
        .close();

    // then
    assertThat(early)
        .hasSize(2)
        .allSatisfy(response -> {
          assertThat(response.getStatusCode().value()).isEqualTo(503);
          assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("5");
          assertThat(response.getBody()).isEqualTo(TOO_EARLY);
          assertClosedToOtherSites(response);
        });
    assertThat(output)
        .contains("Refused request: The laws are still being loaded")
        .doesNotContain("Internal failure");
  }

  @Test
  void shouldRefuseToReadWhileOtherActsAreBeingReplaced() {
    // given
    var early = new ArrayList<ResponseEntity<ApiError>>();
    OtherVariant.startOn(database, "graph", "--" + TestProperties.TWO_MADE_UP_ACTS).close();

    // when
    OtherVariant.startOn(database, "graph", starting -> early.addAll(starting.refusedReads()))
        .close();

    // then
    assertThat(early).extracting(ResponseEntity::getBody).containsExactly(TOO_EARLY, TOO_EARLY);
  }

  @Test
  void shouldSearchOnceTheLawsAreStored() {
    // given
    try (var agent = OtherVariant.startOn(database, "graph", OtherVariant::refusedReads)) {

      // when
      var response = agent.searchFor("lantern");

      // then
      assertThat(response.results())
          .extracting(SearchResultResponse::address)
          .containsExactlyElementsOf(
              search(new SearchRequest("lantern", null)).results().stream()
                  .map(SearchResultResponse::address)
                  .toList())
          .contains("lantern:1");
    }
  }

  @Test
  void shouldListTheActsOnceTheyAreStored() {
    // given
    try (var agent = OtherVariant.startOn(database, "graph", OtherVariant::refusedReads)) {

      // when
      var response = agent.acts();

      // then
      assertThat(response.acts()).extracting(ActResponse::key).containsExactly("lantern");
    }
  }

  @ParameterizedTest
  @MethodSource
  void shouldNotTellAnInvalidSearchToTryAgain(String words) {
    // given
    var early = new ArrayList<ResponseEntity<ApiError>>();

    // when
    OtherVariant.startOn(database, "graph", starting -> early.add(starting.refusedSearch(words)))
        .close();

    // then
    assertThat(early)
        .singleElement()
        .satisfies(response -> {
          assertThat(response.getStatusCode().value()).isEqualTo(400);
          assertThat(response.getBody().code()).isEqualTo("AGL-REG-0003");
        });
  }

  static Stream<String> shouldNotTellAnInvalidSearchToTryAgain() {
    return Stream.of(" ", "각 ".repeat(200));
  }
}
