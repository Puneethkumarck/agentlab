package com.agentlab.newsdesk.domain.digest;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.SUMMARY;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draft;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.drafts;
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

class DraftDigestTest {

  static Stream<Arguments> invalidDrafts() {
    return Stream.of(
        arguments(new DraftDigest(drafts(11), 0), "the digest has 11 stories; it holds at most 10"),
        arguments(
            new DraftDigest(List.of(draft(1), draft(99)), 0),
            "story 2 cites item 99, which is not an item of the day"),
        arguments(
            new DraftDigest(List.of(draft(0)), 0),
            "story 1 cites item 0, which is not an item of the day"),
        arguments(new DraftDigest(List.of(draft()), 0), "story 1 cites no item"),
        arguments(new DraftDigest(List.of(draft(2, 2)), 0), "story 1 cites an item twice"),
        arguments(
            new DraftDigest(
                List.of(new DraftStory(List.of(1), Category.MARKET, List.of(), SUMMARY)), 0),
            "story 1 has no topic"),
        arguments(
            new DraftDigest(
                List.of(
                    new DraftStory(List.of(1), Category.MARKET, List.of(Topic.STABLECOIN), " ")),
                0),
            "story 1 has no summary"),
        arguments(new DraftDigest(drafts(10), -1), "storiesNotShown is -1; it cannot be negative"),
        arguments(
            new DraftDigest(drafts(4), 3),
            "storiesNotShown is 3, but the digest has only 4 stories; show up to 10 first"),
        arguments(
            new DraftDigest(List.of(), 1),
            "storiesNotShown is 1, but the digest has only 0 stories; show up to 10 first"));
  }

  static Stream<DraftDigest> validDrafts() {
    return Stream.of(
        new DraftDigest(List.of(), 0),
        new DraftDigest(List.of(draft(1, 2), draft(2)), 0),
        new DraftDigest(drafts(9), 0),
        new DraftDigest(drafts(10), 0),
        new DraftDigest(drafts(10), 2));
  }

  @ParameterizedTest
  @MethodSource("invalidDrafts")
  void shouldNameTheRuleADraftBreaks(DraftDigest draft, String problem) {
    // when
    var problems = draft.problems(dayOf(BUSY_DAY));

    // then
    assertThat(problems).containsExactly(problem);
  }

  @ParameterizedTest
  @MethodSource("validDrafts")
  void shouldFindNoProblemInAValidDraft(DraftDigest draft) {
    // when
    var problems = draft.problems(dayOf(BUSY_DAY));

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldCiteTheItemsOfTheDayInTheDraftsOrder() {
    // given
    var draft = new DraftDigest(List.of(draft(5, 2), draft(1)), 0);

    // when
    var digest = draft.citing(dayOf(BUSY_DAY), true);

    // then
    assertThat(digest)
        .isEqualTo(
            new Digest(
                List.of(
                    new Story(
                        Category.BUSINESS,
                        List.of(Topic.STABLECOIN),
                        SUMMARY,
                        List.of(item(BUSY_DAY, 5), item(BUSY_DAY, 2))),
                    new Story(
                        Category.BUSINESS,
                        List.of(Topic.STABLECOIN),
                        SUMMARY,
                        List.of(item(BUSY_DAY, 1)))),
                0,
                true));
  }

  @Test
  void shouldHaveNothingInScopeOnlyWithoutStoriesAndCount() {
    // when
    var nothing =
        Stream.of(new DraftDigest(List.of(), 0), new DraftDigest(drafts(1), 0))
            .map(DraftDigest::hasNothingInScope)
            .toList();

    // then
    assertThat(nothing).containsExactly(true, false);
  }
}
