package com.agentlab.newsdesk.domain.digest;

import java.util.List;

public record Digest(List<Story> stories, int storiesNotShown, boolean storiesNotShownApproximate) {

  public Digest {
    stories = List.copyOf(stories);
  }
}
