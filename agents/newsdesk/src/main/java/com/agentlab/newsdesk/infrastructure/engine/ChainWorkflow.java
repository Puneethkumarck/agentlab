package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.application.config.VariantProperties;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Grouping;
import com.agentlab.newsdesk.domain.digest.Selection;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.engine.mapper.ChainReplyMapper;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;
import com.agentlab.platform.stage.StageReply;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChainWorkflow implements DigestWorkflow {

  public static final String SELECT = "select";
  public static final String GROUP = "group";
  public static final String WRITE = "write";

  private static final boolean COUNTED_BY_THE_MODEL = false;

  private final StageCaller stages;
  private final DigestPrompts prompts;
  private final ChainReplyMapper mapper;
  private final VariantProperties variants;

  @Override
  public Variant variant() {
    return Variant.CHAIN;
  }

  @Override
  public RunBudget budget(NewsDay day) {
    return variants.chain().budget(day.items().size());
  }

  @Override
  public String promptVersions() {
    return prompts.chainVersions();
  }

  @Override
  public DigestRun run(RunContext run, NewsDay day) {
    var output =
        StageOutput.of(SELECT, SelectionReply.class, reply -> mapper.toDomain(reply).problems(day));
    var reply = stages.call(run, prompts.select(day), itemsOf(day.items()), output);
    return next(run, SELECT, reply, selected -> group(run, day, mapper.toDomain(selected)));
  }

  private DigestRun group(RunContext run, NewsDay day, Selection selection) {
    if (selection.isEmpty()) {
      return new DigestRun.NotFound(run.id());
    }
    var output =
        StageOutput.of(
            GROUP, GroupingReply.class, reply -> mapper.toDomain(reply).problems(selection));
    var reply = stages.call(run, prompts.group(day, selection), itemsOf(selection.of(day)), output);
    return next(run, GROUP, reply, grouped -> write(run, day, mapper.toDomain(grouped)));
  }

  private DigestRun write(RunContext run, NewsDay day, Grouping grouping) {
    var output =
        StageOutput.of(
            WRITE, WritingReply.class, reply -> mapper.toDomain(reply).problems(grouping));
    var stories = IntStream.rangeClosed(1, grouping.shown().size()).boxed().toList();
    var reply = stages.call(run, prompts.write(day, grouping), StageInput.stories(stories), output);
    return next(
        run,
        WRITE,
        reply,
        written ->
            new DigestRun.Answered(
                run.id(),
                mapper.toDomain(written).draft(grouping).citing(day, COUNTED_BY_THE_MODEL)));
  }

  private static <T> DigestRun next(
      RunContext run, String stage, StageReply<T> reply, Function<T, DigestRun> next) {
    return switch (reply) {
      case StageReply.Valid<T>(var value) -> next.apply(value);
      case StageReply.Invalid<T>(var problems) -> {
        log.info("run {} stage {} still invalid: {} problems", run.id(), stage, problems.size());
        yield new DigestRun.InvalidAnswer(run.id(), stage);
      }
      case StageReply.Stopped<T>(var outcome) -> new DigestRun.Stopped(run.id(), outcome);
    };
  }

  private static StageInput itemsOf(List<FeedItem> items) {
    return StageInput.items(items.stream().map(FeedItem::number).toList());
  }
}
