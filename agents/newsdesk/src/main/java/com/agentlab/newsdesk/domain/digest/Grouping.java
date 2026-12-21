package com.agentlab.newsdesk.domain.digest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

public record Grouping(List<StoryGroup> stories) {

  public Grouping {
    stories = List.copyOf(stories);
  }

  public List<StoryGroup> shown() {
    return stories.stream().limit(DraftDigest.MAX_STORIES).toList();
  }

  public int storiesNotShown() {
    return stories.size() - shown().size();
  }

  public List<String> problems(Selection selection) {
    var problems = new ArrayList<String>();
    IntStream.range(0, stories.size())
        .filter(index -> stories.get(index).items().isEmpty())
        .mapToObj(index -> "story %d has no item".formatted(index + 1))
        .forEach(problems::add);
    var grouped = stories.stream().flatMap(story -> story.items().stream()).toList();
    grouped.stream()
        .distinct()
        .filter(item -> !selection.items().contains(item))
        .map("item %d is in a story, but it is not one of the items you were given"::formatted)
        .forEach(problems::add);
    var seen = new HashSet<Integer>();
    grouped.stream()
        .filter(item -> !seen.add(item))
        .distinct()
        .map("item %d is in a story more than once; put it in exactly one story"::formatted)
        .forEach(problems::add);
    selection.items().stream()
        .filter(item -> !seen.contains(item))
        .map("item %d is in no story"::formatted)
        .forEach(problems::add);
    return List.copyOf(problems);
  }
}
