package com.agentlab.newsdesk.infrastructure.db.digest;

import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.domain.digest.Topic;

import java.util.List;

public record DigestDocument(
    List<StoryDocument> stories, int storiesNotShown, boolean storiesNotShownApproximate) {

  public record StoryDocument(
      Category category, List<Topic> topics, String summary, List<Integer> items) {}
}
