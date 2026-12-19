package com.agentlab.newsdesk.infrastructure.engine;

import static java.util.stream.Collectors.joining;

import com.agentlab.newsdesk.application.config.PromptProperties;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.prompt.PromptRegistry;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DigestPrompts {

  static final String RELEVANCE_RULE = "relevance-rule";
  static final String RANKING_RULE = "ranking-rule";
  static final String BASELINE_SYSTEM = "baseline-system";
  static final String NEWS_DAY = "news-day";
  static final String ITEM_TAG = "item";

  private final PromptRegistry prompts;
  private final PromptProperties versions;

  public List<Message> baseline(NewsDay day) {
    var system =
        text(BASELINE_SYSTEM, versions.baselineSystem())
            .replace("%RELEVANCE_RULE%", text(RELEVANCE_RULE, versions.relevanceRule()))
            .replace("%RANKING_RULE%", text(RANKING_RULE, versions.rankingRule()));
    var user =
        text(NEWS_DAY, versions.newsDay())
            .replace("%DATE%", day.date().toString())
            .replace(
                "%ITEMS%", day.items().stream().map(DigestPrompts::fenced).collect(joining("\n")));
    return List.of(new SystemMessage(system), new UserMessage(user));
  }

  public String baselineVersions() {
    return String.join(
        ",",
        BASELINE_SYSTEM + "@" + versions.baselineSystem(),
        RELEVANCE_RULE + "@" + versions.relevanceRule(),
        RANKING_RULE + "@" + versions.rankingRule(),
        NEWS_DAY + "@" + versions.newsDay());
  }

  private String text(String id, String version) {
    return prompts.load(id, version).text().strip();
  }

  private static String fenced(FeedItem item) {
    return Fence.wrap(
        ITEM_TAG,
        Integer.toString(item.number()),
        "feed: %s\ntitle: %s\nteaser: %s".formatted(item.feed(), item.title(), item.teaser()));
  }
}
