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

import java.util.List;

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
    var text =
        recording
            .replies()
            .getLast()
            .path("content")
            .valueStream()
            .filter(block -> "text".equals(block.path("type").asString("")))
            .findFirst()
            .orElseThrow();
    var digest = JSON.readTree(text.path("text").asString());
    return new DigestResponse(
        digest.path("stories").valueStream().map(story -> story(story, day)).toList(),
        digest.path("storiesNotShown").asInt(),
        true);
  }

  private static StoryResponse story(JsonNode story, NewsDayState day) {
    return new StoryResponse(
        story.path("category").asString(),
        story.path("topics").valueStream().map(JsonNode::asString).toList(),
        story.path("summary").asString(),
        story
            .path("citations")
            .valueStream()
            .map(number -> citation(item(day, number.asInt())))
            .toList());
  }
}
