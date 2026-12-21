package com.agentlab.newsdesk.domain.digest;

import static com.agentlab.newsdesk.domain.digest.Vote.Answer.FAILED;
import static com.agentlab.newsdesk.domain.digest.Vote.Answer.IN_SCOPE;
import static com.agentlab.newsdesk.domain.digest.Vote.Answer.OUT_OF_SCOPE;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.votesOn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.domain.digest.Vote.Answer;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class VotesTest {

  static Stream<Arguments> ballots() {
    return Stream.of(
        arguments(List.of(IN_SCOPE, IN_SCOPE, IN_SCOPE), true),
        arguments(List.of(IN_SCOPE, OUT_OF_SCOPE, IN_SCOPE), true),
        arguments(List.of(FAILED, IN_SCOPE, IN_SCOPE), true),
        arguments(List.of(IN_SCOPE, OUT_OF_SCOPE, OUT_OF_SCOPE), false),
        arguments(List.of(IN_SCOPE, FAILED, FAILED), false),
        arguments(List.of(IN_SCOPE, FAILED, OUT_OF_SCOPE), false));
  }

  @ParameterizedTest
  @MethodSource("ballots")
  void shouldSelectAnItemWithTwoVotesOfThree(List<Answer> answers, boolean isSelected) {
    // given
    var votes = new Votes(votesOn(7, answers.toArray(Answer[]::new)));

    // when
    var selection = votes.selection();

    // then
    assertThat(selection).isEqualTo(new Selection(isSelected ? List.of(7) : List.of()));
  }

  @Test
  void shouldSelectItemsInTheOrderOfTheirNumbers() {
    // given
    var votes =
        new Votes(
            Stream.of(
                    votesOn(12, IN_SCOPE, IN_SCOPE, IN_SCOPE),
                    votesOn(3, IN_SCOPE, IN_SCOPE, IN_SCOPE),
                    votesOn(5, OUT_OF_SCOPE, OUT_OF_SCOPE, OUT_OF_SCOPE))
                .flatMap(List::stream)
                .toList());

    // when
    var selection = votes.selection();

    // then
    assertThat(selection).isEqualTo(new Selection(List.of(3, 12)));
  }

  @ParameterizedTest
  @CsvSource({
    "0, 0, false",
    "12, 0, false",
    "12, 1, false",
    "12, 2, true",
    "30, 3, false",
    "30, 4, true",
    "9, 1, true"
  })
  void shouldAllowOneFailedVoteInTen(int cast, int failed, boolean tooMany) {
    // given
    var votes =
        new Votes(
            Stream.concat(
                    Collections.nCopies(failed, new Vote(1, FAILED)).stream(),
                    Collections.nCopies(cast - failed, new Vote(1, IN_SCOPE)).stream())
                .toList());

    // when
    var isTooMany = votes.tooManyFailed();

    // then
    assertThat(isTooMany).isEqualTo(tooMany);
  }
}
