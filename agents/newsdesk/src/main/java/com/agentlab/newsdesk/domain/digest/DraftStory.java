package com.agentlab.newsdesk.domain.digest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record DraftStory(
    List<Integer> citations, Category category, List<Topic> topics, String summary) {

  public DraftStory {
    citations = List.copyOf(citations);
    topics = List.copyOf(topics);
  }

  List<String> problems(int position, Set<Integer> itemsOfTheDay) {
    var problems = new ArrayList<String>();
    if (citations.isEmpty()) {
      problems.add("story %d cites no item".formatted(position));
    }
    citations.stream()
        .distinct()
        .filter(item -> !itemsOfTheDay.contains(item))
        .map(item ->
            "story %d cites item %d, which is not an item of the day".formatted(position, item))
        .forEach(problems::add);
    if (new HashSet<>(citations).size() < citations.size()) {
      problems.add("story %d cites an item twice".formatted(position));
    }
    if (topics.isEmpty()) {
      problems.add("story %d has no topic".formatted(position));
    }
    if (summary.isBlank()) {
      problems.add("story %d has no summary".formatted(position));
    }
    return problems;
  }
}
