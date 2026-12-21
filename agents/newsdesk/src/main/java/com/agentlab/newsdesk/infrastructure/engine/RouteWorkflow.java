package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.application.config.VariantProperties;
import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Grouping;
import com.agentlab.newsdesk.domain.digest.StoryText;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.digest.Writing;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.engine.mapper.RouteReplyMapper;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RouteWorkflow implements DigestWorkflow {

  private static final boolean COUNTED_BY_THE_MODEL = false;

  private final StoryPlanner planner;
  private final StageCaller stages;
  private final DigestPrompts prompts;
  private final RouteReplyMapper mapper;
  private final VariantProperties variants;

  public static String writerOf(Category category) {
    return switch (category) {
      case REGULATION -> "write-regulation";
      case MARKET -> "write-market";
      case TECHNOLOGY -> "write-technology";
      case BUSINESS -> "write-business";
    };
  }

  @Override
  public Variant variant() {
    return Variant.ROUTE;
  }

  @Override
  public RunBudget budget(NewsDay day) {
    return variants.route().budget(day.items().size());
  }

  @Override
  public String promptVersions() {
    return prompts.routeVersions();
  }

  @Override
  public DigestRun run(RunContext run, NewsDay day) {
    return planner.plan(run, day, grouping -> writeAfter(List.of(), run, day, grouping));
  }

  private DigestRun writeAfter(
      List<StoryText> written, RunContext run, NewsDay day, Grouping grouping) {
    var stories = grouping.shown();
    if (written.size() == stories.size()) {
      return new DigestRun.Answered(
          run.id(), new Writing(written).draft(grouping).citing(day, COUNTED_BY_THE_MODEL));
    }
    var story = stories.get(written.size());
    var number = written.size() + 1;
    var writer = writerOf(story.category());
    var output =
        StageOutput.of(
            writer, StoryReply.class, reply -> mapper.toDomain(number, reply).problems());
    var reply =
        stages.call(
            run, prompts.writeStory(day, story), StageInput.stories(List.of(number)), output);
    return StageTransition.next(
        run,
        writer,
        reply,
        text ->
            writeAfter(
                Stream.concat(written.stream(), Stream.of(mapper.toDomain(number, text))).toList(),
                run,
                day,
                grouping));
  }
}
