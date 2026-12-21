package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.application.config.VariantProperties;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.EditorVerdict;
import com.agentlab.newsdesk.domain.digest.Review;
import com.agentlab.newsdesk.domain.digest.ScoredDraft;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.engine.mapper.DigestReplyMapper;
import com.agentlab.newsdesk.infrastructure.engine.mapper.ReviewReplyMapper;
import com.agentlab.platform.checkpoint.EarlierRun;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.Stream;

import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EvaluatorWorkflow implements DigestWorkflow {

  public static final String DRAFT = "draft";
  public static final String EDIT = "edit";
  public static final String REWRITE = "rewrite";

  private static final int MOST_REWRITES = 2;
  private static final boolean COUNTED_BY_THE_MODEL = true;

  private final StageCaller stages;
  private final DigestPrompts prompts;
  private final DigestReplyMapper drafts;
  private final ReviewReplyMapper reviews;
  private final VariantProperties variants;

  @Override
  public Variant variant() {
    return Variant.EVALUATOR_OPTIMIZER;
  }

  @Override
  public RunBudget budget(NewsDay day) {
    return variants.evaluatorOptimizer().budget(day.items().size());
  }

  @Override
  public RunBudget resumedBudget(NewsDay day, EarlierRun earlier) {
    return budget(day).plusSteps(earlier.stepsToRepeat());
  }

  @Override
  public String promptVersions() {
    return prompts.evaluatorVersions();
  }

  @Override
  public DigestRun run(RunContext run, NewsDay day) {
    var input = StageInput.items(day.items().stream().map(FeedItem::number).toList());
    return write(run, day, DRAFT, prompts.draft(day), input, List.of());
  }

  private DigestRun write(
      RunContext run,
      NewsDay day,
      String stage,
      List<Message> messages,
      StageInput input,
      List<ScoredDraft> scored) {
    var output =
        StageOutput.of(stage, DigestReply.class, reply -> drafts.toDomain(reply).problems(day));
    return StageTransition.next(
        run,
        stage,
        stages.call(run, messages, input, output),
        reply -> edit(run, day, drafts.toDomain(reply), scored));
  }

  private DigestRun edit(RunContext run, NewsDay day, DraftDigest draft, List<ScoredDraft> scored) {
    if (draft.hasNothingInScope()) {
      return scored.isEmpty()
          ? new DigestRun.NotFound(run.id())
          : answered(run, day, scored, false, scored.size());
    }
    var number = scored.size() + 1;
    var output =
        StageOutput.of(EDIT, ReviewReply.class, reply -> reviews.toDomain(reply).problems());
    return StageTransition.next(
        run,
        EDIT,
        stages.call(run, prompts.edit(day, number, draft), about(number), output),
        reply -> decide(run, day, draft, reviews.toDomain(reply), scored));
  }

  private DigestRun decide(
      RunContext run, NewsDay day, DraftDigest draft, Review review, List<ScoredDraft> earlier) {
    var scored =
        Stream.concat(earlier.stream(), Stream.of(new ScoredDraft(draft, review.score()))).toList();
    var isPassed = review.score() >= variants.evaluatorOptimizer().passMark();
    if (isPassed || earlier.size() == MOST_REWRITES) {
      return answered(run, day, scored, isPassed, earlier.size());
    }
    var number = scored.size();
    var messages = prompts.rewrite(day, number, draft, review);
    return write(run, day, REWRITE, messages, about(number), scored);
  }

  private static DigestRun answered(
      RunContext run, NewsDay day, List<ScoredDraft> scored, boolean isPassed, int rewrites) {
    var best = ScoredDraft.best(scored);
    return new DigestRun.Answered(
        run.id(),
        best.draft().citing(day, COUNTED_BY_THE_MODEL),
        new EditorVerdict(isPassed, best.score(), rewrites));
  }

  private static StageInput about(int draft) {
    return StageInput.drafts(List.of(draft));
  }
}
