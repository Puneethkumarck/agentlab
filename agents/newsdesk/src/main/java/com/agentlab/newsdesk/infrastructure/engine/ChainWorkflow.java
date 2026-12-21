package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.application.config.VariantProperties;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Grouping;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.engine.mapper.ChainReplyMapper;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;

import lombok.RequiredArgsConstructor;

import java.util.stream.IntStream;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChainWorkflow implements DigestWorkflow {

  public static final String WRITE = "write";

  private static final boolean COUNTED_BY_THE_MODEL = false;

  private final StoryPlanner planner;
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
    return planner.plan(run, day, grouping -> write(run, day, grouping));
  }

  private DigestRun write(RunContext run, NewsDay day, Grouping grouping) {
    var output =
        StageOutput.of(
            WRITE, WritingReply.class, reply -> mapper.toDomain(reply).problems(grouping));
    var stories = IntStream.rangeClosed(1, grouping.shown().size()).boxed().toList();
    var reply = stages.call(run, prompts.write(day, grouping), StageInput.stories(stories), output);
    return StageTransition.next(
        run,
        WRITE,
        reply,
        written ->
            new DigestRun.Answered(
                run.id(),
                mapper.toDomain(written).draft(grouping).citing(day, COUNTED_BY_THE_MODEL)));
  }
}
