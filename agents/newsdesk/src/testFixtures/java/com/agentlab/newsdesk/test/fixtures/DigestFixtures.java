package com.agentlab.newsdesk.test.fixtures;

import static java.util.stream.Collectors.joining;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.api.model.CitationResponse;
import com.agentlab.newsdesk.api.model.StoryResponse;
import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.domain.digest.Digest;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.DraftStory;
import com.agentlab.newsdesk.domain.digest.Story;
import com.agentlab.newsdesk.domain.digest.StoryGroup;
import com.agentlab.newsdesk.domain.digest.StoryText;
import com.agentlab.newsdesk.domain.digest.Topic;
import com.agentlab.newsdesk.domain.digest.Vote;
import com.agentlab.newsdesk.domain.digest.Vote.Answer;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.ItemLink;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.platform.run.RunId;

import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

@NoArgsConstructor(access = PRIVATE)
public final class DigestFixtures {

  public static final String SUMMARY = "A bank moved money.";
  public static final String NOTHING_IN_SCOPE = reply(0);

  public static NewsDay dayOf(NewsDayState state) {
    return switch (state) {
      case NewsDayState.Complete complete -> complete.day();
      case NewsDayState.Partial partial -> partial.day();
      default -> throw new IllegalArgumentException("No day in " + state);
    };
  }

  public static FeedItem item(NewsDayState state, int number) {
    return dayOf(state).items().get(number - 1);
  }

  public static DraftStory draft(Integer... items) {
    return new DraftStory(List.of(items), Category.BUSINESS, List.of(Topic.STABLECOIN), SUMMARY);
  }

  public static List<DraftStory> drafts(int count) {
    return IntStream.rangeClosed(1, count).mapToObj(DigestFixtures::draft).toList();
  }

  public static DigestRun answeredNearDuplicates(DraftStory... stories) {
    var digest =
        new DraftDigest(List.of(stories), 0).citing(dayOf(FixtureDays.NEAR_DUPLICATE_DAY), false);
    return new DigestRun.Answered(RunId.random(), digest);
  }

  public static DraftStory draftOf(Category category, Integer... items) {
    return new DraftStory(List.of(items), category, List.of(Topic.STABLECOIN), SUMMARY);
  }

  public static StoryGroup groupOf(Category category, Integer... items) {
    return new StoryGroup(List.of(items), category);
  }

  public static String storyOf(Category category, Integer... items) {
    return "{\"items\":%s,\"category\":\"%s\"}".formatted(List.of(items), category);
  }

  public static String writtenStory() {
    return "{\"topics\":[\"STABLECOIN\"],\"summary\":\"%s\"}".formatted(SUMMARY);
  }

  public static StoryGroup group(Integer... items) {
    return new StoryGroup(List.of(items), Category.BUSINESS);
  }

  public static List<StoryGroup> groups(int count) {
    return IntStream.rangeClosed(1, count).mapToObj(DigestFixtures::group).toList();
  }

  public static StoryText storyText(int story) {
    return new StoryText(story, List.of(Topic.STABLECOIN), SUMMARY);
  }

  public static List<StoryText> storyTexts(int count) {
    return IntStream.rangeClosed(1, count).mapToObj(DigestFixtures::storyText).toList();
  }

  public static String reply(int storiesNotShown, String... stories) {
    return "{\"stories\":[%s],\"storiesNotShown\":%d}"
        .formatted(String.join(",", stories), storiesNotShown);
  }

  public static String story(String summary, int... items) {
    return "{\"citations\":[%s],\"category\":\"BUSINESS\",\"topics\":[\"STABLECOIN\"],\"summary\":\"%s\"}"
        .formatted(Arrays.stream(items).mapToObj(String::valueOf).collect(joining(",")), summary);
  }

  public static String[] storiesCiting(int firstItem, int lastItem) {
    return IntStream.rangeClosed(firstItem, lastItem)
        .mapToObj(item -> story(SUMMARY, item))
        .toArray(String[]::new);
  }

  public static String review(int score, String... changes) {
    return "{\"changes\":[%s],\"score\":%d}"
        .formatted(Arrays.stream(changes).map("\"%s\""::formatted).collect(joining(",")), score);
  }

  public static String vote(boolean inScope) {
    return "{\"inScope\":%s}".formatted(inScope);
  }

  public static List<Vote> votesOn(int item, Answer... answers) {
    return Arrays.stream(answers).map(answer -> new Vote(item, answer)).toList();
  }

  public static String selected(Integer... items) {
    return "{\"items\":%s}".formatted(List.of(items));
  }

  public static String grouped(String... stories) {
    return "{\"stories\":[%s]}".formatted(String.join(",", stories));
  }

  public static String storyWith(Integer... items) {
    return "{\"items\":%s,\"category\":\"BUSINESS\"}".formatted(List.of(items));
  }

  public static String[] storiesWith(int firstItem, int lastItem) {
    return IntStream.rangeClosed(firstItem, lastItem)
        .mapToObj(DigestFixtures::storyWith)
        .toArray(String[]::new);
  }

  public static String written(int stories) {
    return grouped(
        IntStream.rangeClosed(1, stories)
            .mapToObj(
                "{\"story\":%d,\"topics\":[\"STABLECOIN\"],\"summary\":\"A bank moved money.\"}"
                    ::formatted)
            .toArray(String[]::new));
  }

  public static String writtenAs(String summary) {
    return grouped(
        "{\"story\":1,\"topics\":[\"STABLECOIN\"],\"summary\":\"%s\"}".formatted(summary));
  }

  public static Digest digestOf(int storiesNotShown, Story... stories) {
    return new Digest(List.of(stories), storiesNotShown, false);
  }

  public static Story storyLinking(String summary, String... links) {
    return new Story(
        Category.REGULATION,
        List.of(Topic.STABLECOIN, Topic.ONCHAIN_PAYMENTS),
        summary,
        Arrays.stream(links)
            .map(link ->
                new FeedItem(
                    1,
                    "tollgate",
                    new ItemLink(link),
                    "Title <!here>",
                    "Teaser",
                    null,
                    Instant.EPOCH))
            .toList());
  }

  public static StoryResponse storyOf(NewsDayState state, String summary, int... items) {
    return new StoryResponse(
        "BUSINESS",
        List.of("STABLECOIN"),
        summary,
        Arrays.stream(items).mapToObj(number -> citation(item(state, number))).toList());
  }

  public static StoryResponse storyOf(NewsDayState state, Category category, int... items) {
    var story = storyOf(state, SUMMARY, items);
    return new StoryResponse(category.name(), story.topics(), story.summary(), story.citations());
  }

  public static List<StoryResponse> storiesOf(NewsDayState state, int firstItem, int lastItem) {
    return IntStream.rangeClosed(firstItem, lastItem)
        .mapToObj(item -> storyOf(state, SUMMARY, item))
        .toList();
  }

  public static CitationResponse citation(FeedItem item) {
    return new CitationResponse(item.number(), item.feed(), item.title(), item.link().value());
  }
}
