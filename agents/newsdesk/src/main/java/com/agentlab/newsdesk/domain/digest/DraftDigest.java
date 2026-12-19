package com.agentlab.newsdesk.domain.digest;

import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;

import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.NewsDay;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;

public record DraftDigest(List<DraftStory> stories, int storiesNotShown) {

  public static final int MAX_STORIES = 10;

  public DraftDigest {
    stories = List.copyOf(stories);
  }

  public boolean hasNothingInScope() {
    return stories.isEmpty() && storiesNotShown == 0;
  }

  public List<String> problems(NewsDay day) {
    var items = day.items().stream().map(FeedItem::number).collect(toSet());
    var problems = new ArrayList<String>();
    if (stories.size() > MAX_STORIES) {
      problems.add(
          "the digest has %d stories; it holds at most %d".formatted(stories.size(), MAX_STORIES));
    }
    if (storiesNotShown < 0) {
      problems.add("storiesNotShown is %d; it cannot be negative".formatted(storiesNotShown));
    }
    if (storiesNotShown > 0 && stories.size() < MAX_STORIES) {
      problems.add(
          "storiesNotShown is %d, but the digest has only %d stories; show up to %d first"
              .formatted(storiesNotShown, stories.size(), MAX_STORIES));
    }
    IntStream.range(0, stories.size())
        .mapToObj(index -> stories.get(index).problems(index + 1, items))
        .forEach(problems::addAll);
    return List.copyOf(problems);
  }

  public Digest citing(NewsDay day, boolean storiesNotShownApproximate) {
    var items = day.items().stream().collect(toMap(FeedItem::number, Function.identity()));
    return new Digest(
        stories.stream()
            .map(story ->
                new Story(
                    story.category(),
                    story.topics(),
                    story.summary(),
                    story.citations().stream().map(items::get).toList()))
            .toList(),
        storiesNotShown,
        storiesNotShownApproximate);
  }
}
