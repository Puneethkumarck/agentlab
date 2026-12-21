package com.agentlab.newsdesk.test.fixtures;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.vote;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;

import com.agentlab.newsdesk.domain.digest.Votes;
import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.StageRequest;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

public final class VoteRecordings {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String YES = endTurn(vote(true));
  private static final String NO = endTurn(vote(false));

  private final List<StageRequest> requests = new ArrayList<>();
  private final List<JsonNode> replies = new ArrayList<>();

  private VoteRecordings() {}

  public static VoteRecordings votes() {
    return new VoteRecordings();
  }

  public static VoteRecordings unanimous(int items, Integer... inScope) {
    var recording = votes();
    var chosen = List.of(inScope);
    IntStream.rangeClosed(1, items)
        .forEach(item -> recording.item(item, chosen.contains(item) ? Votes.PER_ITEM : 0));
    return recording;
  }

  public VoteRecordings item(int item, int votesFor) {
    return item(
        item,
        IntStream.rangeClosed(1, Votes.PER_ITEM)
            .mapToObj(vote -> vote <= votesFor ? YES : NO)
            .toArray(String[]::new));
  }

  public VoteRecordings item(int item, String... bodies) {
    return stage("vote", "items=" + item, bodies);
  }

  public VoteRecordings stage(String stage, String input, String... bodies) {
    for (var body : bodies) {
      requests.add(new StageRequest(stage, input));
      replies.add(JSON.readTree(body));
    }
    return this;
  }

  public ModelRecording recording() {
    return ModelRecording.of(
        "votes", "Scripted votes", LocalDate.parse("2026-12-21"), requests, replies);
  }
}
