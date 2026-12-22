package com.agentlab.coach.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.wiremock.AnthropicStubs;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class RecordedReplyFixtures {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String LAUNCH_REPLY = "Stand with your back to the wind.";
  private static final String EPISODE =
      EpisodeFixtures.episodeReply("Nothing was hard.", "Go on.", "launch");

  public static final List<String> CONCEPT_READ =
      List.of(
          ReplyFixtures.read("toolu_1", "wind"),
          ReplyFixtures.reply("toolu_2", ReplyFixtures.WIND_REPLY, "wind"),
          EPISODE);
  public static final List<String> FACT_REMEMBERED =
      List.of(
          ReplyFixtures.read("toolu_3", "launch"),
          proposingEvenings(),
          MemoryFixtures.checked("SUPPORTED"),
          EPISODE);

  private static final List<String> THE_OTHERS =
      List.of(
          ReplyFixtures.read("toolu_5", "wind"),
          ReplyFixtures.reply("toolu_6", ReplyFixtures.WIND_REPLY, "wind"),
          ReplyFixtures.reply("toolu_7", "The pull stays the same.", "wind"),
          ReplyFixtures.summary("The learner asked about the wind."),
          ReplyFixtures.read("toolu_8", "launch"),
          ReplyFixtures.reply("toolu_9", LAUNCH_REPLY, "launch"),
          EPISODE,
          ReplyFixtures.read("toolu_10", "launch"),
          ReplyFixtures.reply("toolu_11", LAUNCH_REPLY, "launch"),
          EPISODE,
          ReplyFixtures.read("toolu_12", "launch"),
          ReplyFixtures.reply("toolu_13", LAUNCH_REPLY, "launch"),
          EPISODE,
          AnswerFixtures.marked(
              AnswerFixtures.made(1, "the pull is never the same"),
              AnswerFixtures.made(2, "the kite comes down")),
          ReplyFixtures.read("toolu_14", "wind"),
          ReplyFixtures.reply("toolu_15", "A steady wind carries a kite.", "wind"),
          EPISODE);

  public static String[] everyScenario() {
    return Stream.of(CONCEPT_READ, FACT_REMEMBERED, THE_OTHERS)
        .flatMap(List::stream)
        .toArray(String[]::new);
  }

  public static List<JsonNode> replies(String... bodies) {
    return Stream.of(bodies).map(JSON::readTree).toList();
  }

  public static JsonNode from(String model) {
    var reply = (ObjectNode) JSON.readTree(AnthropicStubs.endTurn("Hello"));
    return reply.put("model", model);
  }

  @SuppressWarnings("unchecked")
  private static String proposingEvenings() {
    return MemoryFixtures.proposing(
            "toolu_4",
            LAUNCH_REPLY,
            MemoryFixtures.proposed("fact", MemoryFixtures.EVENINGS, MemoryFixtures.EVENINGS_SAID))
        .replace("\"concepts\":[]", "\"concepts\":[\"launch\"]");
  }
}
