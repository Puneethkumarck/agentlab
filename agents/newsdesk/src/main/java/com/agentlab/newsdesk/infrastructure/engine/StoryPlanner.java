package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Grouping;
import com.agentlab.newsdesk.domain.digest.Selection;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.engine.mapper.ChainReplyMapper;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.function.Function;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StoryPlanner {

  public static final String SELECT = "select";
  public static final String GROUP = "group";

  private final StageCaller stages;
  private final DigestPrompts prompts;
  private final ChainReplyMapper mapper;

  DigestRun plan(RunContext run, NewsDay day, Function<Grouping, DigestRun> write) {
    var output =
        StageOutput.of(SELECT, SelectionReply.class, reply -> mapper.toDomain(reply).problems(day));
    var reply = stages.call(run, prompts.select(day), itemsOf(day.items()), output);
    return StageTransition.next(
        run, SELECT, reply, selected -> group(run, day, mapper.toDomain(selected), write));
  }

  private DigestRun group(
      RunContext run, NewsDay day, Selection selection, Function<Grouping, DigestRun> write) {
    if (selection.isEmpty()) {
      return new DigestRun.NotFound(run.id());
    }
    var output =
        StageOutput.of(
            GROUP, GroupingReply.class, reply -> mapper.toDomain(reply).problems(selection));
    var reply = stages.call(run, prompts.group(day, selection), itemsOf(selection.of(day)), output);
    return StageTransition.next(
        run, GROUP, reply, grouped -> write.apply(mapper.toDomain(grouped)));
  }

  private static StageInput itemsOf(List<FeedItem> items) {
    return StageInput.items(items.stream().map(FeedItem::number).toList());
  }
}
