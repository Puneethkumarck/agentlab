package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.application.config.VariantProperties;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Grouping;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.engine.mapper.ChainReplyMapper;
import com.agentlab.platform.checkpoint.EarlierRun;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageOutput;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrchestratorWorkflow implements DigestWorkflow {

  public static final String PLAN = "plan";

  private final StoryWorkers workers;
  private final StageCaller stages;
  private final DigestPrompts prompts;
  private final ChainReplyMapper mapper;
  private final VariantProperties variants;

  @Override
  public Variant variant() {
    return Variant.ORCHESTRATOR_WORKERS;
  }

  @Override
  public RunBudget budget(NewsDay day) {
    return variants.orchestratorWorkers().budget(day.items().size());
  }

  @Override
  public RunBudget resumedBudget(NewsDay day, EarlierRun earlier) {
    return budget(day).plusSteps(earlier.stepsToRepeat());
  }

  @Override
  public String promptVersions() {
    return prompts.orchestratorVersions();
  }

  @Override
  public DigestRun run(RunContext run, NewsDay day) {
    var output =
        StageOutput.of(PLAN, GroupingReply.class, reply -> mapper.toDomain(reply).problems(day));
    var reply = stages.call(run, prompts.plan(day), StoryPlanner.itemsOf(day.items()), output);
    return StageTransition.next(
        run, PLAN, reply, planned -> write(run, day, mapper.toDomain(planned)));
  }

  private DigestRun write(RunContext run, NewsDay day, Grouping plan) {
    return plan.stories().isEmpty()
        ? new DigestRun.NotFound(run.id())
        : workers.write(run, day, plan);
  }
}
