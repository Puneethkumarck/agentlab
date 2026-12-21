package com.agentlab.newsdesk.domain.digest;

import static java.util.stream.Collectors.toMap;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;

public record Writing(List<StoryText> stories) {

  public Writing {
    stories = List.copyOf(stories);
  }

  public List<String> problems(Grouping grouping) {
    var given = IntStream.rangeClosed(1, grouping.shown().size()).boxed().toList();
    var problems = new ArrayList<String>();
    var seen = new HashSet<Integer>();
    for (var text : stories) {
      if (!given.contains(text.story())) {
        problems.add("story %d is not one of the stories you were given".formatted(text.story()));
      } else if (!seen.add(text.story())) {
        problems.add("story %d is written more than once".formatted(text.story()));
      }
      problems.addAll(text.problems());
    }
    given.stream()
        .filter(story -> !seen.contains(story))
        .map("story %d is not written"::formatted)
        .forEach(problems::add);
    return List.copyOf(problems);
  }

  public DraftDigest draft(Grouping grouping) {
    var texts = stories.stream().collect(toMap(StoryText::story, Function.identity()));
    var groups = grouping.shown();
    return new DraftDigest(
        IntStream.range(0, groups.size())
            .mapToObj(index -> story(groups.get(index), texts.get(index + 1)))
            .toList(),
        grouping.storiesNotShown());
  }

  private static DraftStory story(StoryGroup group, StoryText text) {
    return new DraftStory(group.items(), group.category(), text.topics(), text.summary());
  }
}
