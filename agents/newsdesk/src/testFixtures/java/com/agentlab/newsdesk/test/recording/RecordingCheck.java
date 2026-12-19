package com.agentlab.newsdesk.test.recording;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.domain.digest.Digest;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.newsday.FeedItem;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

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
    if (recorded.replies().size() != 1) {
      problems.add("expected 1 reply, got %d".formatted(recorded.replies().size()));
    }
    if (recorded.requests().size() != recorded.replies().size()) {
      problems.add("a request names no stage and input");
    }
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
}
