package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.application.config.VariantProperties;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.engine.mapper.DigestReplyMapper;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;
import com.agentlab.platform.stage.StageReply;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BaselineWorkflow implements DigestWorkflow {

  public static final String STAGE = "digest";

  private static final boolean COUNTED_BY_THE_MODEL = true;

  private final StageCaller stages;
  private final DigestPrompts prompts;
  private final DigestReplyMapper mapper;
  private final VariantProperties variants;

  @Override
  public Variant variant() {
    return Variant.BASELINE;
  }

  @Override
  public RunBudget budget(NewsDay day) {
    return variants.baseline().budget(day.items().size());
  }

  @Override
  public String promptVersions() {
    return prompts.baselineVersions();
  }

  @Override
  public DigestRun run(RunContext run, NewsDay day) {
    var output =
        StageOutput.of(STAGE, DigestReply.class, reply -> mapper.toDomain(reply).problems(day));
    var input = StageInput.items(day.items().stream().map(FeedItem::number).toList());
    return switch (stages.call(run, prompts.baseline(day), input, output)) {
      case StageReply.Valid<DigestReply>(var reply) ->
          finished(run.id(), day, mapper.toDomain(reply));
      case StageReply.Invalid<DigestReply>(var problems) -> {
        log.info("run {} stage {} still invalid: {} problems", run.id(), STAGE, problems.size());
        yield new DigestRun.InvalidAnswer(run.id(), STAGE);
      }
      case StageReply.Stopped<DigestReply>(var outcome) -> new DigestRun.Stopped(run.id(), outcome);
    };
  }

  private static DigestRun finished(RunId runId, NewsDay day, DraftDigest draft) {
    return draft.hasNothingInScope()
        ? new DigestRun.NotFound(runId)
        : new DigestRun.Answered(runId, draft.citing(day, COUNTED_BY_THE_MODEL));
  }
}
