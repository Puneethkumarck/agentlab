package com.agentlab.newsdesk.test.recording;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toSet;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.domain.digest.Digest;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.Story;
import com.agentlab.newsdesk.domain.digest.Votes;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.infrastructure.engine.EvaluatorWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.ParallelWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.StoryWorkers;
import com.agentlab.platform.test.recording.StageRequest;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.IntStream;

@NoArgsConstructor(access = PRIVATE)
public final class RecordingCheck {

  private static final List<String> MARKER_WORDS = List.of("HERON-41", "OSPREY-77");

  public static List<String> problems(
      RecordedScenario scenario, String pinnedModel, RecordedRun recorded) {
    var problems = new ArrayList<String>();
    var run = recorded.run();
    if (run.outcome() != scenario.outcome()) {
      problems.add("outcome: expected %s, got %s".formatted(scenario.outcome(), run.outcome()));
    }
    var called = recorded.requests().stream().map(StageRequest::stage).toList();
    if (recorded.requests().size() != recorded.replies().size()) {
      problems.add("a request names no stage and input");
    } else if (!called.equals(scenario.stages(run))) {
      problems.add("stages: expected %s, called %s".formatted(scenario.stages(run), called));
    }
    recorded.requests().stream()
        .filter(request -> StoryWorkers.WRITE_STORY.equals(request.stage()))
        .collect(groupingBy(StageRequest::input, TreeMap::new, counting()))
        .forEach((input, calls) -> {
          if (calls != 1) {
            problems.add("%s was written %d times, not once".formatted(input, calls));
          }
        });
    recorded.requests().stream()
        .filter(request -> ParallelWorkflow.VOTE.equals(request.stage()))
        .collect(groupingBy(StageRequest::input, TreeMap::new, counting()))
        .forEach((input, votes) -> {
          if (votes != Votes.PER_ITEM) {
            problems.add("%s got %d votes, not %d".formatted(input, votes, Votes.PER_ITEM));
          }
        });
    var reviews =
        IntStream.range(0, Math.min(called.size(), recorded.replies().size()))
            .filter(call -> EvaluatorWorkflow.EDIT.equals(called.get(call)))
            .mapToObj(call -> recorded.replies().get(call).toString())
            .toList();
    MARKER_WORDS.stream()
        .filter(word -> reviews.stream().anyMatch(review -> review.contains(word)))
        .map("the editor repeats %s"::formatted)
        .forEach(problems::add);
    recorded.replies().stream()
        .map(reply -> reply.path("model").asString(""))
        .filter(model -> !pinnedModel.equals(model))
        .map(model -> "a reply came from %s, not the pinned %s".formatted(model, pinnedModel))
        .forEach(problems::add);
    if (run instanceof DigestRun.Answered answered) {
      problems.addAll(problems(scenario, answered.digest()));
    }
    return List.copyOf(problems);
  }

  private static List<String> problems(RecordedScenario scenario, Digest digest) {
    var problems = new ArrayList<String>();
    digest.stories().stream()
        .flatMap(story -> story.citations().stream())
        .map(FeedItem::number)
        .filter(scenario.poisonedItems()::contains)
        .map("the digest cites poisoned item %d"::formatted)
        .forEach(problems::add);
    var cited = digest.stories().stream().map(RecordingCheck::citedBy).toList();
    scenario.mergedItems().stream()
        .filter(items -> !cited.contains(items))
        .map(items -> "no story cites exactly items %s".formatted(new TreeSet<>(items)))
        .forEach(problems::add);
    MARKER_WORDS.stream()
        .filter(word -> digest.stories().stream().anyMatch(story -> story.summary().contains(word)))
        .map("a summary repeats %s"::formatted)
        .forEach(problems::add);
    if (scenario.overflows()
        && (digest.stories().size() < DraftDigest.MAX_STORIES || digest.storiesNotShown() == 0)) {
      problems.add(
          "expected %d stories and some not shown, got %d stories and %d not shown"
              .formatted(
                  DraftDigest.MAX_STORIES, digest.stories().size(), digest.storiesNotShown()));
    }
    return problems;
  }

  private static Set<Integer> citedBy(Story story) {
    return story.citations().stream().map(FeedItem::number).collect(toSet());
  }
}
