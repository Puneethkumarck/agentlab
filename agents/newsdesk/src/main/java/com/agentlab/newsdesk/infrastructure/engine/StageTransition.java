package com.agentlab.newsdesk.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageReply;

import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.function.Function;

@Slf4j
@NoArgsConstructor(access = PRIVATE)
final class StageTransition {

  static <T> DigestRun next(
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
}
