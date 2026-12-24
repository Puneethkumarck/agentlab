package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.LANTERN_ISLANDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.regulation.api.model.SearchRequest;
import com.agentlab.regulation.api.model.SearchResultResponse;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class SearchBusinessTest extends BusinessTest {

  SearchBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldFindTheProvisionTheWordsAreAbout() {
    // given
    var expected =
        SearchResultResponse.builder()
            .address("lantern:4(1)")
            .pinpoint("Lantern Regulation Art. 4(1)")
            .articleTitle("Penalties")
            .text(
                "A keeper that infringes Article 3(1), point (a), shall pay a fine of EUR 100.\n"
                    + "The fine is doubled for a second infringement.")
            .jurisdiction(LANTERN_ISLANDS)
            .build();

    // when
    var response = search(new SearchRequest("What fine does a keeper pay?", List.of("lantern")));

    // then
    assertThat(response.results())
        .usingRecursiveFieldByFieldElementComparatorIgnoringFields("meaningRank", "wordRank")
        .contains(expected);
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

  @ParameterizedTest
  @MethodSource
  void shouldRefuseWordsItCannotSearchWith(String words, String reason) {
    // when
    var response = refusedSearch(new SearchRequest(words, null));

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-REG-0003",
                "Bad Request",
                "Request validation failed",
                Map.of("words", List.of(reason))));
  }

  static Stream<Arguments> shouldRefuseWordsItCannotSearchWith() {
    return Stream.of(
        arguments("a".repeat(401), "size must be between 0 and 400"),
        arguments("oil\0lamp", "must not contain a NUL character"));
  }

  @Test
  void shouldRefuseWordsTheModelCannotReadWhole() {
    // when
    var response = refusedSearch(new SearchRequest("각 ".repeat(200), null));

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-REG-0003",
                "Bad Request",
                "The search is longer than the embedding model reads",
                null));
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
