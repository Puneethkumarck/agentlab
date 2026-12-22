package com.agentlab.newsdesk.domain.digest;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.SUMMARY;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.group;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.groups;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyText;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyTexts;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class WritingTest {

  static Stream<Arguments> writings() {
    return Stream.of(
        arguments(new Writing(List.of(storyText(2), storyText(1))), 2, List.of()),
        arguments(new Writing(storyTexts(10)), 12, List.of()),
        arguments(
            new Writing(storyTexts(11)),
            12,
            List.of("story 11 is not one of the stories you were given")),
        arguments(new Writing(List.of(storyText(1))), 2, List.of("story 2 is not written")),
        arguments(
            new Writing(List.of(storyText(1), storyText(1))),
            1,
            List.of("story 1 is written more than once")),
        arguments(
            new Writing(List.of(new StoryText(1, List.of(), " "))),
            1,
            List.of("story 1 has no topic", "story 1 has no summary")));
  }

  @ParameterizedTest
  @MethodSource("writings")
  void shouldNameTheRulesAWritingBreaks(Writing writing, int stories, List<String> expected) {
    // when
    var problems = writing.problems(new Grouping(groups(stories)));

    // then
    assertThat(problems).isEqualTo(expected);
  }

  @Test
  void shouldTakeOrderCitationsAndCategoryFromTheGrouping() {
    // given
    var grouping = new Grouping(List.of(group(4, 5), group(1)));
    var writing =
        new Writing(
            List.of(
                new StoryText(2, List.of(Topic.STABLECOIN), "Second."),
                new StoryText(1, List.of(Topic.STABLECOIN), SUMMARY)));

    // when
    var draft = writing.draft(grouping);

    // then
    assertThat(draft)
        .isEqualTo(
            new DraftDigest(
                List.of(
                    new DraftStory(
                        List.of(4, 5), Category.BUSINESS, List.of(Topic.STABLECOIN), SUMMARY),
                    new DraftStory(
                        List.of(1), Category.BUSINESS, List.of(Topic.STABLECOIN), "Second.")),
                0));
  }

  @Test
  void shouldLeaveOutTheStoriesBeyondTheTenthAndCountThem() {
    // given
    var grouping = new Grouping(groups(12));

    // when
    var draft = new Writing(storyTexts(10)).draft(grouping);

    // then
    assertThat(draft)
        .extracting(written -> written.stories().size(), DraftDigest::storiesNotShown)
        .containsExactly(10, 2);
  }
}
