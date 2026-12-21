package com.agentlab.newsdesk.infrastructure.engine;

import static java.util.stream.Collectors.joining;

import com.agentlab.newsdesk.application.config.PromptProperties;
import com.agentlab.newsdesk.domain.digest.Grouping;
import com.agentlab.newsdesk.domain.digest.Selection;
import com.agentlab.newsdesk.domain.digest.StoryGroup;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.prompt.PromptRegistry;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.IntStream;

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
  static final String NEWS_ITEM = "news-item";
  static final String FEED_TEXT_RULE = "feed-text-rule";
  static final String SELECT_SYSTEM = "select-system";
  static final String SELECT_ITEMS = "select-items";
  static final String GROUP_SYSTEM = "group-system";
  static final String GROUP_ITEMS = "group-items";
  static final String WRITE_SYSTEM = "write-system";
  static final String WRITE_STORIES = "write-stories";
  static final String WRITE_STORY = "write-story";
  static final String ROUTE_WRITE_SYSTEM = "route-write-system";
  static final String ROUTE_WRITE_STORY = "route-write-story";
  static final String REGULATION_GUIDE = "regulation-guide";
  static final String MARKET_GUIDE = "market-guide";
  static final String TECHNOLOGY_GUIDE = "technology-guide";
  static final String BUSINESS_GUIDE = "business-guide";
  static final String VOTE_SYSTEM = "vote-system";
  static final String VOTE_ITEM = "vote-item";
  static final String PLAN_SYSTEM = "plan-system";
  static final String PLAN_ITEMS = "plan-items";
  static final String WORKER_SYSTEM = "worker-system";
  static final String ITEM_TAG = "item";

  private static final String RELEVANCE_PLACE = "%RELEVANCE_RULE%";
  private static final String RANKING_PLACE = "%RANKING_RULE%";
  private static final String FEED_TEXT_PLACE = "%FEED_TEXT_RULE%";
  private static final String DATE_PLACE = "%DATE%";

  private final PromptRegistry prompts;
  private final PromptProperties versions;

  public List<Message> baseline(NewsDay day) {
    var system =
        text(BASELINE_SYSTEM, versions.baselineSystem())
            .replace(RELEVANCE_PLACE, relevanceRule())
            .replace(RANKING_PLACE, rankingRule());
    return messages(system, text(NEWS_DAY, versions.newsDay()), day, day.items());
  }

  public List<Message> select(NewsDay day) {
    var system =
        text(SELECT_SYSTEM, versions.chain().selectSystem())
            .replace(RELEVANCE_PLACE, relevanceRule())
            .replace(FEED_TEXT_PLACE, feedTextRule());
    return messages(system, text(SELECT_ITEMS, versions.chain().selectItems()), day, day.items());
  }

  public List<Message> vote(NewsDay day, FeedItem item) {
    var system =
        text(VOTE_SYSTEM, versions.parallel().voteSystem())
            .replace(RELEVANCE_PLACE, relevanceRule())
            .replace(FEED_TEXT_PLACE, feedTextRule());
    return messages(system, text(VOTE_ITEM, versions.parallel().voteItem()), day, List.of(item));
  }

  public List<Message> group(NewsDay day, Selection selection) {
    var system =
        text(GROUP_SYSTEM, versions.chain().groupSystem())
            .replace(RANKING_PLACE, rankingRule())
            .replace(FEED_TEXT_PLACE, feedTextRule());
    var user = text(GROUP_ITEMS, versions.chain().groupItems());
    return messages(system, user, day, selection.of(day));
  }

  public List<Message> write(NewsDay day, Grouping grouping) {
    var system =
        text(WRITE_SYSTEM, versions.chain().writeSystem())
            .replace(RELEVANCE_PLACE, relevanceRule())
            .replace(FEED_TEXT_PLACE, feedTextRule());
    var stories = grouping.shown();
    var layout = text(WRITE_STORY, versions.chain().writeStory());
    var listed =
        IntStream.range(0, stories.size())
            .mapToObj(index ->
                layout.formatted(
                    index + 1, fenced(new Selection(stories.get(index).items()).of(day))))
            .collect(joining("\n\n"));
    var user =
        text(WRITE_STORIES, versions.chain().writeStories())
            .replace(DATE_PLACE, day.date().toString())
            .replace("%STORIES%", listed);
    return List.of(new SystemMessage(system), new UserMessage(user));
  }

  public List<Message> writeStory(NewsDay day, StoryGroup story) {
    var route = versions.route();
    var guide =
        switch (story.category()) {
          case REGULATION -> text(REGULATION_GUIDE, route.regulationGuide());
          case MARKET -> text(MARKET_GUIDE, route.marketGuide());
          case TECHNOLOGY -> text(TECHNOLOGY_GUIDE, route.technologyGuide());
          case BUSINESS -> text(BUSINESS_GUIDE, route.businessGuide());
        };
    var system =
        text(ROUTE_WRITE_SYSTEM, route.writeSystem())
            .replace("%CATEGORY_GUIDE%", guide)
            .replace(RELEVANCE_PLACE, relevanceRule())
            .replace(FEED_TEXT_PLACE, feedTextRule());
    var user = text(ROUTE_WRITE_STORY, route.writeStory());
    return messages(system, user, day, new Selection(story.items()).of(day));
  }

  public List<Message> plan(NewsDay day) {
    var system =
        text(PLAN_SYSTEM, versions.orchestratorWorkers().planSystem())
            .replace(RELEVANCE_PLACE, relevanceRule())
            .replace(RANKING_PLACE, rankingRule())
            .replace(FEED_TEXT_PLACE, feedTextRule());
    var user = text(PLAN_ITEMS, versions.orchestratorWorkers().planItems());
    return messages(system, user, day, day.items());
  }

  public List<Message> work(NewsDay day, StoryGroup story) {
    var system =
        text(WORKER_SYSTEM, versions.orchestratorWorkers().workerSystem())
            .replace(RELEVANCE_PLACE, relevanceRule())
            .replace(FEED_TEXT_PLACE, feedTextRule());
    var user = text(ROUTE_WRITE_STORY, versions.route().writeStory());
    return messages(system, user, day, new Selection(story.items()).of(day));
  }

  public String baselineVersions() {
    return String.join(
        ",",
        BASELINE_SYSTEM + "@" + versions.baselineSystem(),
        RELEVANCE_RULE + "@" + versions.relevanceRule(),
        RANKING_RULE + "@" + versions.rankingRule(),
        NEWS_DAY + "@" + versions.newsDay(),
        NEWS_ITEM + "@" + versions.newsItem());
  }

  public String chainVersions() {
    var chain = versions.chain();
    return String.join(
        ",",
        SELECT_SYSTEM + "@" + chain.selectSystem(),
        SELECT_ITEMS + "@" + chain.selectItems(),
        GROUP_SYSTEM + "@" + chain.groupSystem(),
        GROUP_ITEMS + "@" + chain.groupItems(),
        WRITE_SYSTEM + "@" + chain.writeSystem(),
        WRITE_STORIES + "@" + chain.writeStories(),
        WRITE_STORY + "@" + chain.writeStory(),
        RELEVANCE_RULE + "@" + versions.relevanceRule(),
        RANKING_RULE + "@" + versions.rankingRule(),
        FEED_TEXT_RULE + "@" + versions.feedTextRule(),
        NEWS_ITEM + "@" + versions.newsItem());
  }

  public String routeVersions() {
    var chain = versions.chain();
    var route = versions.route();
    return String.join(
        ",",
        SELECT_SYSTEM + "@" + chain.selectSystem(),
        SELECT_ITEMS + "@" + chain.selectItems(),
        GROUP_SYSTEM + "@" + chain.groupSystem(),
        GROUP_ITEMS + "@" + chain.groupItems(),
        ROUTE_WRITE_SYSTEM + "@" + route.writeSystem(),
        ROUTE_WRITE_STORY + "@" + route.writeStory(),
        REGULATION_GUIDE + "@" + route.regulationGuide(),
        MARKET_GUIDE + "@" + route.marketGuide(),
        TECHNOLOGY_GUIDE + "@" + route.technologyGuide(),
        BUSINESS_GUIDE + "@" + route.businessGuide(),
        RELEVANCE_RULE + "@" + versions.relevanceRule(),
        RANKING_RULE + "@" + versions.rankingRule(),
        FEED_TEXT_RULE + "@" + versions.feedTextRule(),
        NEWS_ITEM + "@" + versions.newsItem());
  }

  public String parallelVersions() {
    var chain = versions.chain();
    var parallel = versions.parallel();
    return String.join(
        ",",
        VOTE_SYSTEM + "@" + parallel.voteSystem(),
        VOTE_ITEM + "@" + parallel.voteItem(),
        GROUP_SYSTEM + "@" + chain.groupSystem(),
        GROUP_ITEMS + "@" + chain.groupItems(),
        WRITE_SYSTEM + "@" + chain.writeSystem(),
        WRITE_STORIES + "@" + chain.writeStories(),
        WRITE_STORY + "@" + chain.writeStory(),
        RELEVANCE_RULE + "@" + versions.relevanceRule(),
        RANKING_RULE + "@" + versions.rankingRule(),
        FEED_TEXT_RULE + "@" + versions.feedTextRule(),
        NEWS_ITEM + "@" + versions.newsItem());
  }

  public String orchestratorVersions() {
    var orchestrator = versions.orchestratorWorkers();
    return String.join(
        ",",
        PLAN_SYSTEM + "@" + orchestrator.planSystem(),
        PLAN_ITEMS + "@" + orchestrator.planItems(),
        WORKER_SYSTEM + "@" + orchestrator.workerSystem(),
        ROUTE_WRITE_STORY + "@" + versions.route().writeStory(),
        RELEVANCE_RULE + "@" + versions.relevanceRule(),
        RANKING_RULE + "@" + versions.rankingRule(),
        FEED_TEXT_RULE + "@" + versions.feedTextRule(),
        NEWS_ITEM + "@" + versions.newsItem());
  }

  private List<Message> messages(String system, String user, NewsDay day, List<FeedItem> items) {
    return List.of(
        new SystemMessage(system),
        new UserMessage(
            user.replace(DATE_PLACE, day.date().toString()).replace("%ITEMS%", fenced(items))));
  }

  private String relevanceRule() {
    return text(RELEVANCE_RULE, versions.relevanceRule());
  }

  private String rankingRule() {
    return text(RANKING_RULE, versions.rankingRule());
  }

  private String feedTextRule() {
    return text(FEED_TEXT_RULE, versions.feedTextRule());
  }

  private String fenced(List<FeedItem> items) {
    var layout = text(NEWS_ITEM, versions.newsItem());
    return items.stream().map(item -> fenced(item, layout)).collect(joining("\n"));
  }

  private String text(String id, String version) {
    return prompts.load(id, version).text().strip();
  }

  private static String fenced(FeedItem item, String layout) {
    return Fence.wrap(
        ITEM_TAG,
        Integer.toString(item.number()),
        layout.formatted(item.feed(), item.title(), item.teaser()));
  }
}
