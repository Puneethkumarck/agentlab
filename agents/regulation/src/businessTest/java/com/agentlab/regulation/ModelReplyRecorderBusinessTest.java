package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.searchFor;
import static com.agentlab.regulation.test.fixtures.RecordingTestFixtures.scriptedReplies;
import static com.agentlab.regulation.test.recording.RecordedScenario.DEFINED_TERM;
import static com.agentlab.regulation.test.recording.RecordedScenario.DIRECT_ANSWER;
import static com.agentlab.regulation.test.recording.RecordedScenario.FOLLOWED_REFERENCE;
import static com.agentlab.regulation.test.recording.RecordedScenario.NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.recording.ModelReplyRecorder;
import com.agentlab.regulation.test.recording.RecordedScenario;
import com.agentlab.regulation.test.recording.ScenarioFiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class ModelReplyRecorderBusinessTest {

  private static final LocalDate TODAY = LocalDate.parse("2026-12-22");
  private static final String KEY = "--spring.ai.anthropic.api-key=test-key-not-real";

  @TempDir private Path directory;
  private final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());

  @BeforeEach
  void resetTheModel() {
    SharedWireMock.server().resetAll();
  }

  @Test
  void shouldRecordEveryScenario() {
    // given
    anthropic.stubConversation(
        Arrays.stream(RecordedScenario.values())
            .flatMap(scenario -> scriptedReplies(scenario).stream())
            .toArray(String[]::new));
    var files = new ScenarioFiles(directory);
    var recorder = new ModelReplyRecorder(SharedWireMock.baseUrl(), files, TODAY);

    // when
    var missed = recorder.record(RecordedScenario.named(), KEY);

    // then
    assertThat(missed).isEmpty();
    assertThat(files.recorded()).containsExactly(RecordedScenario.values());
    assertThat(files.load(DEFINED_TERM))
        .extracting(
            ModelRecording::scenario,
            ModelRecording::question,
            ModelRecording::model,
            ModelRecording::recordedAt,
            recording -> recording.replies().size())
        .containsExactly("defined-term", DEFINED_TERM.question(), "claude-opus-5-5", TODAY, 2);
  }

  @Test
  void shouldKeepTheEarlierRecordingAndGoOnWhenARunEndsOtherwise(CapturedOutput output)
      throws IOException {
    // given
    var earlier = Files.writeString(directory.resolve("direct-answer.json"), "earlier");
    anthropic.stubConversation(
        Stream.of(
                List.of(searchFor("toolu_1", "sale"), notFound("toolu_2", "the duty")),
                List.of(searchFor("toolu_1", "record"), claims("toolu_2", "lantern:4(2)")),
                scriptedReplies(NOT_FOUND))
            .flatMap(List::stream)
            .toArray(String[]::new));
    var recorder =
        new ModelReplyRecorder(SharedWireMock.baseUrl(), new ScenarioFiles(directory), TODAY);

    // when
    var missed = recorder.record(List.of(DIRECT_ANSWER, FOLLOWED_REFERENCE, NOT_FOUND), KEY);

    // then
    assertThat(missed).containsExactly("direct-answer", "followed-reference");
    assertThat(earlier).hasContent("earlier");
    assertThat(directory.toFile().list())
        .containsExactlyInAnyOrder("direct-answer.json", "not-found.json");
    assertThat(output)
        .contains(
            "Not recorded direct-answer: outcome: expected ANSWERED, got NOT_FOUND",
            "Not recorded followed-reference: lookups: expected follow_references, got"
                + " [search_provisions]");
  }

  @Test
  void shouldGoOnAfterAModelThatFails(CapturedOutput output) {
    // given
    anthropic.stubFailure(400);
    var recorder =
        new ModelReplyRecorder(SharedWireMock.baseUrl(), new ScenarioFiles(directory), TODAY);

    // when
    var missed = recorder.record(List.of(DIRECT_ANSWER, NOT_FOUND), KEY);

    // then
    assertThat(missed).containsExactly("direct-answer", "not-found");
    assertThat(directory).isEmptyDirectory();
    assertThat(output).contains("Not recorded not-found: ");
  }
}
