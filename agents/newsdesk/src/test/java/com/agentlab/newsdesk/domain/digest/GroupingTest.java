package com.agentlab.newsdesk.domain.digest;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.group;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.groups;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.QUIET_DAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class GroupingTest {

  private static final Selection SELECTED = new Selection(List.of(1, 2, 5));

  static Stream<Arguments> groupings() {
    return Stream.of(
        arguments(new Grouping(List.of(group(5, 1), group(2))), List.of()),
        arguments(new Grouping(List.of(group(1, 2, 5), group())), List.of("story 2 has no item")),
        arguments(
            new Grouping(List.of(group(1, 2, 5), group(3))),
            List.of("item 3 is in a story, but it is not one of the items you were given")),
        arguments(
            new Grouping(List.of(group(1, 2), group(2, 5))),
            List.of("item 2 is in a story more than once; put it in exactly one story")),
        arguments(
            new Grouping(List.of(group(1, 1, 2, 5))),
            List.of("item 1 is in a story more than once; put it in exactly one story")),
        arguments(
            new Grouping(List.of(group(2))),
            List.of("item 1 is in no story", "item 5 is in no story")),
        arguments(
            new Grouping(List.of()),
            List.of("item 1 is in no story", "item 2 is in no story", "item 5 is in no story")));
  }

  static Stream<Arguments> plans() {
    return Stream.of(
        arguments(new Grouping(List.of(group(4, 1), group(2))), List.of()),
        arguments(new Grouping(List.of()), List.of()),
        arguments(new Grouping(List.of(group(1), group())), List.of("story 2 has no item")),
        arguments(
            new Grouping(List.of(group(1, 5))),
            List.of("item 5 is in a story, but it is not one of the items you were given")),
        arguments(
            new Grouping(List.of(group(1, 2), group(2))),
            List.of("item 2 is in a story more than once; put it in exactly one story")));
  }

  @ParameterizedTest
  @MethodSource("plans")
  void shouldLetAPlanLeaveItemsOutButNameEveryOtherRuleItBreaks(
      Grouping plan, List<String> expected) {
    // when
    var problems = plan.problems(dayOf(QUIET_DAY));

    // then
    assertThat(problems).isEqualTo(expected);
  }

  static Stream<Arguments> sizes() {
    return Stream.of(arguments(9, 9, 0), arguments(10, 10, 0), arguments(12, 10, 2));
  }

  @ParameterizedTest
  @MethodSource("groupings")
  void shouldNameTheRulesAGroupingBreaks(Grouping grouping, List<String> expected) {
    // when
    var problems = grouping.problems(SELECTED);

    // then
    assertThat(problems).isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("sizes")
  void shouldShowTheFirstTenStoriesAndCountTheRest(int stories, int shown, int notShown) {
    // when
    var grouping = new Grouping(groups(stories));

    // then
    assertThat(grouping)
        .extracting(Grouping::shown, Grouping::storiesNotShown)
        .containsExactly(groups(shown), notShown);
  }
}
