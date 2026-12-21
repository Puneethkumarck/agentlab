package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.application.config.VariantProperties;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChainWorkflow implements DigestWorkflow {

  private final StoryPlanner planner;
  private final StoryWriter writer;
  private final DigestPrompts prompts;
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
    return planner.plan(run, day, grouping -> writer.write(run, day, grouping));
  }
}
