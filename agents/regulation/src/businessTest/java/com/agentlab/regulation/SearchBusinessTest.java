package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.ApiErrorFixtures.apiError;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.api.model.SearchRequest;
import com.agentlab.regulation.api.model.SearchResultResponse;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class SearchBusinessTest extends BusinessTest {

  SearchBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldFindTheProvisionTheWordsAreAbout() {
    // when
    var response = search(new SearchRequest("What fine does a keeper pay?", List.of("lantern")));

    // then
    assertThat(response.results().getFirst())
        .returns("lantern:4(1)", SearchResultResponse::address)
        .returns("Lantern Regulation Art. 4(1)", SearchResultResponse::pinpoint)
        .returns("Penalties", SearchResultResponse::articleTitle)
        .returns(
            "A keeper that infringes Article 3(1), point (a), shall pay a fine of EUR 100.\n"
                + "The fine is doubled for a second infringement.",
            SearchResultResponse::text);
  }

  @Test
  void shouldRefuseAnActItDoesNotHoldAndNameThoseItDoes() {
    // given
    var request = new SearchRequest("fine", List.of("psd2"));

    // when
    var response = refusedSearch(request);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-REG-0200", "Bad Request", "Not held: psd2. The acts held are: lantern", null));
  }

  @Test
  void shouldRefuseBlankWords() {
    // when
    var response = refusedSearch(new SearchRequest(" ", null));

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-REG-0003",
                "Bad Request",
                "Request validation failed",
                Map.of("words", List.of("must not be blank"))));
  }

  @Test
  void shouldRefuseWordsThatAreTooLong() {
    // when
    var response = refusedSearch(new SearchRequest("a".repeat(401), null));

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody().details().errors()).containsOnlyKeys("words");
  }

  @ParameterizedTest
  @ValueSource(strings = {"{", "[]"})
  void shouldRefuseABodyItCannotRead(String body) {
    // when
    var response = refusedSearch(body);

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody())
        .isEqualTo(apiError("AGL-REG-0003", "Bad Request", "Malformed request body", null));
  }
}
