package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Grouping;
import com.agentlab.newsdesk.domain.digest.StoryText;
import com.agentlab.newsdesk.domain.digest.Writing;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.engine.mapper.RouteReplyMapper;
import com.agentlab.platform.run.ChildRuns;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;
import com.agentlab.platform.stage.StageReply;
import com.agentlab.platform.telemetry.RunTelemetry;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StoryWorkers {

  public static final String WRITE_STORY = "write-story";

  private static final boolean COUNTED_BY_THE_MODEL = false;
  private static final int CALL_AND_REPAIR = 2;

  private final FanOut fanOut;
  private final StageCaller stages;
  private final DigestPrompts prompts;
  private final RouteReplyMapper mapper;
  private final RunTelemetry telemetry;

  DigestRun write(RunContext run, NewsDay day, Grouping plan) {
    var stories = plan.shown();
    var tasks =
        IntStream.rangeClosed(1, stories.size())
            .mapToObj(number -> new Task(number, prompts.work(day, stories.get(number - 1))))
            .toList();
    var saved = tasks.stream().flatMap(task -> saved(run, task).stream()).toList();
    var done = saved.stream().map(StoryText::story).toList();
    var open = tasks.stream().filter(task -> !done.contains(task.story())).toList();
    var failure = new AtomicReference<DigestRun>();
    var written = writeAll(run, open, failure);
    if (failure.get() != null) {
      return failure.get();
    }
    var texts =
        Stream.concat(saved.stream(), written.stream())
            .sorted(Comparator.comparingInt(StoryText::story))
            .toList();
    return new DigestRun.Answered(
        run.id(), new Writing(texts).draft(plan).citing(day, COUNTED_BY_THE_MODEL));
  }

  private List<StoryText> writeAll(
      RunContext run, List<Task> open, AtomicReference<DigestRun> failure) {
    var children = run.children(open.size(), CALL_AND_REPAIR);
    var calls =
        open.stream()
            .<Supplier<Optional<StoryText>>>map(task -> () -> work(run, children, task, failure))
            .toList();
    return fanOut.all(calls).stream().flatMap(Optional::stream).toList();
  }

  private Optional<StoryText> saved(RunContext run, Task task) {
    return stages
        .saved(run, task.messages(), task.input(), output(task))
        .map(reply -> mapper.toDomain(task.story(), reply));
  }

  private Optional<StoryText> work(
      RunContext run, ChildRuns children, Task task, AtomicReference<DigestRun> failure) {
    if (failure.get() != null) {
      return Optional.empty();
    }
    var worker = children.start();
    if (worker.isEmpty()) {
      stop(run, run.stopOutcome().orElseThrow(), failure);
      return Optional.empty();
    }
    try {
      return traced(run, worker.get(), task, failure);
    } finally {
      children.end(worker.get());
    }
  }

  private Optional<StoryText> traced(
      RunContext run, RunContext worker, Task task, AtomicReference<DigestRun> failure) {
    var span = telemetry.startChild(worker);
    var outcome = RunTelemetry.ERROR;
    try {
      var reply = stages.call(worker, task.messages(), task.input(), output(task));
      outcome = outcomeOf(reply).name();
      return textOf(run, reply, task, failure);
    } catch (RuntimeException failed) {
      span.fail(failed);
      if (run.stopOutcome().isEmpty()) {
        throw failed;
      }
      log.warn("run {} story {} failed after the run ended", run.id(), task.story(), failed);
      return Optional.empty();
    } finally {
      span.finish(outcome);
    }
  }

  private Optional<StoryText> textOf(
      RunContext run, StageReply<StoryReply> reply, Task task, AtomicReference<DigestRun> failure) {
    return switch (reply) {
      case StageReply.Valid<StoryReply>(var text) ->
          Optional.of(mapper.toDomain(task.story(), text));
      case StageReply.Invalid<StoryReply>(var problems) -> {
        log.info(
            "run {} story {} still invalid: {} problems", run.id(), task.story(), problems.size());
        stop(run, RunOutcome.INVALID_ANSWER, failure);
        yield Optional.empty();
      }
      case StageReply.Stopped<StoryReply>(var outcome) -> {
        stop(run, outcome, failure);
        yield Optional.empty();
      }
    };
  }

  private static void stop(RunContext run, RunOutcome outcome, AtomicReference<DigestRun> failure) {
    run.stopWith(outcome);
    var first = run.stopOutcome().orElse(outcome);
    failure.compareAndSet(
        null,
        first == RunOutcome.INVALID_ANSWER
            ? new DigestRun.InvalidAnswer(run.id(), WRITE_STORY)
            : new DigestRun.Stopped(run.id(), first));
  }

  private static RunOutcome outcomeOf(StageReply<StoryReply> reply) {
    return switch (reply) {
      case StageReply.Valid<StoryReply> valid -> RunOutcome.ANSWERED;
      case StageReply.Invalid<StoryReply> invalid -> RunOutcome.INVALID_ANSWER;
      case StageReply.Stopped<StoryReply>(var outcome) -> outcome;
    };
  }

  private StageOutput<StoryReply> output(Task task) {
    return StageOutput.of(
        WRITE_STORY, StoryReply.class, reply -> mapper.toDomain(task.story(), reply).problems());
  }

  private record Task(int story, List<Message> messages) {

    StageInput input() {
      return StageInput.stories(List.of(story));
    }
  }
}
