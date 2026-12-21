package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.application.config.VariantProperties;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.digest.Vote;
import com.agentlab.newsdesk.domain.digest.Vote.Answer;
import com.agentlab.newsdesk.domain.digest.Votes;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.engine.mapper.ParallelReplyMapper;
import com.agentlab.platform.checkpoint.EarlierRun;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;
import com.agentlab.platform.stage.StageReply;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ParallelWorkflow implements DigestWorkflow {

  public static final String VOTE = "vote";

  private static final StageOutput<VoteReply> OUTPUT =
      StageOutput.of(VOTE, VoteReply.class, reply -> List.of());

  private final FanOut fanOut;
  private final StoryPlanner planner;
  private final StoryWriter writer;
  private final StageCaller stages;
  private final DigestPrompts prompts;
  private final ParallelReplyMapper mapper;
  private final VariantProperties variants;

  @Override
  public Variant variant() {
    return Variant.PARALLEL;
  }

  @Override
  public RunBudget budget(NewsDay day) {
    return variants.parallel().budget(day.items().size());
  }

  @Override
  public RunBudget resumedBudget(NewsDay day, EarlierRun earlier) {
    var whole = budget(day);
    return new RunBudget(
        whole.maxSteps() + earlier.stepsToRepeat(), whole.tokenBudget(), whole.timeout());
  }

  @Override
  public String promptVersions() {
    return prompts.parallelVersions();
  }

  @Override
  public DigestRun run(RunContext run, NewsDay day) {
    var calls = day.items().stream().flatMap(item -> votesOn(item, run, day)).toList();
    var votes = new Votes(fanOut.all(calls));
    var stop = run.stopOutcome();
    if (stop.isPresent()) {
      return new DigestRun.Stopped(run.id(), stop.get());
    }
    log.info("run {} votes: {} of {} failed", run.id(), votes.failed(), votes.votes().size());
    return votes.tooManyFailed()
        ? new DigestRun.InvalidAnswer(run.id(), VOTE)
        : planner.group(run, day, votes.selection(), grouping -> writer.write(run, day, grouping));
  }

  private Stream<Supplier<Vote>> votesOn(FeedItem item, RunContext run, NewsDay day) {
    return IntStream.rangeClosed(1, Votes.PER_ITEM)
        .mapToObj(number -> () -> vote(item, number, run, day));
  }

  private Vote vote(FeedItem item, int number, RunContext run, NewsDay day) {
    var input = StageInput.items(List.of(item.number()));
    return switch (stages.vote(run, prompts.vote(day, item), input, number, OUTPUT)) {
      case StageReply.Valid<VoteReply>(var reply) -> mapper.toDomain(item.number(), reply);
      case StageReply.Invalid<VoteReply> invalid -> new Vote(item.number(), Answer.FAILED);
      case StageReply.Stopped<VoteReply> stopped -> new Vote(item.number(), Answer.FAILED);
    };
  }
}
