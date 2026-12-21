package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Grouping;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.engine.mapper.ChainReplyMapper;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;

import lombok.RequiredArgsConstructor;

import java.util.stream.IntStream;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StoryWriter {

  public static final String WRITE = "write";

  private static final boolean COUNTED_BY_THE_MODEL = false;

  private final StageCaller stages;
  private final DigestPrompts prompts;
  private final ChainReplyMapper mapper;

  DigestRun write(RunContext run, NewsDay day, Grouping grouping) {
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
