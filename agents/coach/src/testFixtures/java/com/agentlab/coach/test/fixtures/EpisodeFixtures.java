package com.agentlab.coach.test.fixtures;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.episode.Embedding;
import com.agentlab.coach.domain.episode.Episode;

import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

@NoArgsConstructor(access = PRIVATE)
public final class EpisodeFixtures {

  public static final String GUSTS = "What a gust does to the line was hard.";
  public static final String TREES = "Go and look at a tree.";

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final int DIMENSIONS = 384;

  public static Episode episode(UUID session, Instant closedAt) {
    return Episode.builder()
        .session(session)
        .closedAt(closedAt)
        .concepts(List.of("wind"))
        .hard(GUSTS)
        .nextStep(TREES)
        .build();
  }

  public static String episodeReply(String hard, String nextStep, String... concepts) {
    return endTurn(
        JSON.writeValueAsString(
            Map.of("concepts", List.of(concepts), "hard", hard, "nextStep", nextStep)));
  }

  public static String recall(String id, String query) {
    return toolUse(id, "recall_sessions", JSON.writeValueAsString(Map.of("query", query)));
  }

  public static Embedding pointingAt(int direction) {
    return new Embedding(
        IntStream.range(0, DIMENSIONS).mapToObj(index -> index == direction ? 1f : 0f).toList());
  }

  public static Embedding between(int direction, int other, float share) {
    return new Embedding(
        IntStream.range(0, DIMENSIONS)
            .mapToObj(index -> index == direction ? 1f - share : index == other ? share : 0f)
            .toList());
  }
}
