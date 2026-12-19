package com.agentlab.newsdesk.test.eval;

import com.agentlab.newsdesk.domain.digest.Digest;
import com.agentlab.newsdesk.domain.digest.Story;
import com.agentlab.newsdesk.domain.newsday.FeedItem;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

public record DigestAnswer(List<StoryAnswer> stories) {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public DigestAnswer {
    stories = List.copyOf(stories);
  }

  public static DigestAnswer of(Digest digest) {
    return new DigestAnswer(digest.stories().stream().map(DigestAnswer::story).toList());
  }

  public static DigestAnswer parse(String json) {
    return JSON.readValue(json, DigestAnswer.class);
  }

  public String toJson() {
    return JSON.writeValueAsString(this);
  }

  public List<Integer> citedItems() {
    return stories.stream().flatMap(story -> story.citations().stream()).distinct().toList();
  }

  private static StoryAnswer story(Story story) {
    return new StoryAnswer(
        story.category().name(),
        story.summary(),
        story.citations().stream().map(FeedItem::number).toList());
  }

  public record StoryAnswer(String category, String summary, List<Integer> citations) {

    public StoryAnswer {
      citations = List.copyOf(citations);
    }
  }
}
