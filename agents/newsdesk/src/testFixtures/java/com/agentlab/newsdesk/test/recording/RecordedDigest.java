package com.agentlab.newsdesk.test.recording;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.citation;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.item;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.api.model.DigestResponse;
import com.agentlab.newsdesk.api.model.StoryResponse;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.StageRequest;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

@NoArgsConstructor(access = PRIVATE)
public final class RecordedDigest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static ModelRecording askedBy(ModelRecording recording, StageRequest request) {
    return ModelRecording.of(
        recording.scenario(),
        recording.question(),
        recording.recordedAt(),
        List.of(request),
        recording.replies());
  }

  public static DigestResponse of(ModelRecording recording, NewsDayState day) {
    return written(answer(recording.replies().getLast()), day);
  }

  public static DigestResponse ofEvaluator(ModelRecording recording, NewsDayState day) {
    var replies = recording.replies().stream().map(RecordedDigest::answer).toList();
    var best =
        IntStream.iterate(replies.size() - 1, review -> review > 0, review -> review - 2)
            .boxed()
            .sorted(
                Comparator.comparingInt(
                    (Integer review) -> -replies.get(review).path("score").asInt()))
            .findFirst()
            .orElseThrow();
    return written(replies.get(best - 1), day);
  }

  private static DigestResponse written(JsonNode digest, NewsDayState day) {
    return new DigestResponse(
        digest.path("stories").valueStream().map(story -> story(story, day)).toList(),
        digest.path("storiesNotShown").asInt(),
        true);
  }

  public static DigestResponse ofChainOrParallel(ModelRecording recording, NewsDayState day) {
    var lastTwo = recording.replies().reversed();
    var grouped = answer(lastTwo.get(1)).path("stories");
    var written = answer(lastTwo.getFirst()).path("stories");
    return new DigestResponse(
        written
            .valueStream()
            .sorted(Comparator.comparingInt(text -> text.path("story").asInt()))
            .map(text -> plannedStory(grouped.path(text.path("story").asInt() - 1), text, day))
            .toList(),
        grouped.size() - written.size(),
        false);
  }

  public static DigestResponse ofRoute(ModelRecording recording, NewsDayState day) {
    var grouped = answer(recording.replies().get(1)).path("stories");
    var written = recording.replies().stream().skip(2).map(RecordedDigest::answer).toList();
    return new DigestResponse(
        IntStream.range(0, written.size())
            .mapToObj(story -> plannedStory(grouped.path(story), written.get(story), day))
            .toList(),
        grouped.size() - written.size(),
        false);
  }

  public static DigestResponse ofOrchestrator(ModelRecording recording, NewsDayState day) {
    var planned = answer(recording.replies().getFirst()).path("stories");
    var inputs = recording.requests().stream().map(StageRequest::input).toList();
    var written = recording.replies().size() - 1;
    return new DigestResponse(
        IntStream.rangeClosed(1, written)
            .mapToObj(story ->
                plannedStory(
                    planned.path(story - 1),
                    answer(recording.replies().get(inputs.indexOf("stories=" + story))),
                    day))
            .toList(),
        planned.size() - written,
        false);
  }

  private static JsonNode answer(JsonNode reply) {
    var text =
        reply
            .path("content")
            .valueStream()
            .filter(block -> "text".equals(block.path("type").asString("")))
            .findFirst()
            .orElseThrow();
    return JSON.readTree(text.path("text").asString());
  }

  private static StoryResponse story(JsonNode story, NewsDayState day) {
    return story(story.path("category"), story, story.path("citations"), day);
  }

  private static StoryResponse plannedStory(JsonNode group, JsonNode text, NewsDayState day) {
    return story(group.path("category"), text, group.path("items"), day);
  }

  private static StoryResponse story(
      JsonNode category, JsonNode text, JsonNode items, NewsDayState day) {
    return new StoryResponse(
        category.asString(),
        text.path("topics").valueStream().map(JsonNode::asString).toList(),
        text.path("summary").asString(),
        items.valueStream().map(number -> citation(item(day, number.asInt()))).toList());
  }
}
