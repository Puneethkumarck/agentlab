package com.agentlab.platform.test.recording;

import static com.agentlab.platform.test.recording.RecordingFixtures.reply;
import static com.agentlab.platform.test.recording.RecordingFixtures.votes;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModelRecordingsTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final LocalDate RECORDED_AT = LocalDate.of(2026, 12, 18);

  private static final StageRequest ITEM_1 = new StageRequest("relevance", "items=1");
  private static final StageRequest ITEM_2 = new StageRequest("relevance", "items=2");

  @TempDir Path dir;

  @Test
  void shouldStampTheModelTheRepliesName() {
    // given
    var replies = List.of(reply(toolUse("toolu_1", "weather", "{}")), reply(endTurn("Done.")));

    // when
    var recording = ModelRecording.of("weather", "Weather?", RECORDED_AT, replies);

    // then
    assertThat(recording)
        .isEqualTo(
            new ModelRecording(
                "weather", "Weather?", "claude-opus-5-5", RECORDED_AT, List.of(), replies));
  }

  @Test
  void shouldRefuseRepliesFromTwoModels() {
    // given
    var fallback = (ObjectNode) reply(endTurn("Done."));
    fallback.put("model", "claude-sonnet-5-5");

    // when/then
    assertThatThrownBy(() ->
            ModelRecording.of(
                "weather",
                "Weather?",
                RECORDED_AT,
                List.of(reply(toolUse("toolu_1", "weather", "{}")), fallback)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "Recording weather: the replies come from more than one model:"
                + " [claude-opus-5-5, claude-sonnet-5-5]");
  }

  @Test
  void shouldRefuseAReplyThatNamesNoModel() {
    // given
    var unnamed = (ObjectNode) reply(endTurn("Done."));
    unnamed.remove("model");

    // when/then
    assertThatThrownBy(
            () -> ModelRecording.of("weather", "Weather?", RECORDED_AT, List.of(unnamed)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Recording weather: a reply names no model");
  }

  @Test
  void shouldRefuseNoReplies() {
    // when/then
    assertThatThrownBy(() -> ModelRecording.of("weather", "Weather?", RECORDED_AT, List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Recording weather: no replies");
  }

  @Test
  void shouldReadBackWhatItWrote() {
    // given
    var recording =
        ModelRecording.of("weather", "Weather?", RECORDED_AT, List.of(reply(endTurn("Done."))));

    // when
    ModelRecordings.write(dir, recording);

    // then
    assertThat(ModelRecordings.load(dir.resolve("weather.json"))).isEqualTo(recording);
  }

  @Test
  void shouldWriteTheDateAsAnIsoDate() throws IOException {
    // given
    var recording =
        ModelRecording.of("weather", "Weather?", RECORDED_AT, List.of(reply(endTurn("Done."))));

    // when
    ModelRecordings.write(dir, recording);

    // then
    assertThat(JSON.readTree(Files.readString(dir.resolve("weather.json"))).get("recordedAt"))
        .isEqualTo(JSON.readTree("\"2026-12-18\""));
  }

  @Test
  void shouldLoadARecordingFromTheClasspath() {
    // when
    var recording = ModelRecordings.resource("sample");

    // then
    assertThat(recording)
        .isEqualTo(
            new ModelRecording(
                "sample",
                "Weather?",
                "claude-opus-5-5",
                RECORDED_AT,
                List.of(),
                List.of(reply(endTurn("Done.")))));
  }

  @Test
  void shouldReadBackTheStageDataBesideEachReply() {
    // given
    var recording = votes(ITEM_1, ITEM_2);

    // when
    ModelRecordings.write(dir, recording);

    // then
    assertThat(ModelRecordings.load(dir.resolve("votes.json"))).isEqualTo(recording);
    assertThat(recording.requests()).containsExactly(ITEM_1, ITEM_2);
  }

  @Test
  void shouldWriteNoStageDataWhenThereIsNone() throws IOException {
    // given
    var recording = ModelRecordings.resource("two-steps");

    // when
    ModelRecordings.write(dir, recording);

    // then
    assertThat(JSON.readTree(Files.readString(dir.resolve("two-steps.json"))).has("requests"))
        .isFalse();
  }

  @Test
  void shouldRefuseStageDataForOnlySomeReplies() {
    // given
    var replies = List.of(reply(endTurn("one")), reply(endTurn("two")));

    // when/then
    assertThatThrownBy(
            () -> ModelRecording.of("votes", "Which?", RECORDED_AT, List.of(ITEM_1), replies))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Recording votes: 1 stage requests for 2 replies");
  }
}
