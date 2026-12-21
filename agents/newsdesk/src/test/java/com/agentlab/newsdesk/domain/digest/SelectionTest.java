package com.agentlab.newsdesk.domain.digest;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.item;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.BUSY_DAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SelectionTest {

  static Stream<Arguments> selections() {
    return Stream.of(
        arguments(new Selection(List.of()), List.of()),
        arguments(new Selection(List.of(14, 1)), List.of()),
        arguments(
            new Selection(List.of(1, 15, 0)),
            List.of(
                "the selection names item 15, which is not an item of the day",
                "the selection names item 0, which is not an item of the day")),
        arguments(new Selection(List.of(2, 2)), List.of("the selection names an item twice")));
  }

  @ParameterizedTest
  @MethodSource("selections")
  void shouldNameTheRulesASelectionBreaks(Selection selection, List<String> expected) {
    // when
    var problems = selection.problems(dayOf(BUSY_DAY));

    // then
    assertThat(problems).isEqualTo(expected);
  }

  @Test
  void shouldGiveTheSelectedItemsInTheOrderOfTheDay() {
    // given
    var selection = new Selection(List.of(9, 2));

    // when
    var items = selection.of(dayOf(BUSY_DAY));

    // then
    assertThat(items).containsExactly(item(BUSY_DAY, 2), item(BUSY_DAY, 9));
  }
}
