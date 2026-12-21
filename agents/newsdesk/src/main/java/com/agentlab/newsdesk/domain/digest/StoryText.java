package com.agentlab.newsdesk.domain.digest;

import java.util.ArrayList;
import java.util.List;

public record StoryText(int story, List<Topic> topics, String summary) {

  public StoryText {
    topics = List.copyOf(topics);
  }

  public List<String> problems() {
    var problems = new ArrayList<String>();
    if (topics.isEmpty()) {
      problems.add("story %d has no topic".formatted(story));
    }
    if (summary.isBlank()) {
      problems.add("story %d has no summary".formatted(story));
    }
    return List.copyOf(problems);
  }
}
