package com.agentlab.newsdesk.domain.digest;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draft;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ScoredDraftTest {

  static Stream<Arguments> scores() {
    return Stream.of(
        arguments(List.of(6, 7, 5), 2), arguments(List.of(7, 4, 7), 3), arguments(List.of(3), 1));
  }

  @ParameterizedTest
  @MethodSource("scores")
  void shouldPickTheHighestScoreAndTheLatestOnATie(List<Integer> scores, int expected) {
    // given
    var scored =
        IntStream.rangeClosed(1, scores.size())
            .mapToObj(number ->
                new ScoredDraft(new DraftDigest(List.of(draft(number)), 0), scores.get(number - 1)))
            .toList();

    // when
    var best = ScoredDraft.best(scored);

    // then
    assertThat(best).isEqualTo(scored.get(expected - 1));
  }
}
