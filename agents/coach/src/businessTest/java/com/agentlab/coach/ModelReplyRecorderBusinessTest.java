package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episodeReply;
import static com.agentlab.coach.test.fixtures.RecordedReplyFixtures.CONCEPT_READ;
import static com.agentlab.coach.test.fixtures.RecordedReplyFixtures.FACT_REMEMBERED;
import static com.agentlab.coach.test.fixtures.RecordedReplyFixtures.everyScenario;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.notFound;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.read;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.coach.test.eval.ScenarioSet;
import com.agentlab.coach.test.fixtures.RecordedReplyFixtures;
import com.agentlab.coach.test.recording.ModelReplyRecorder;
import com.agentlab.coach.test.recording.RecordedScenarios;
import com.agentlab.coach.test.recording.RecordingReplay;
import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.ModelRecordings;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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
  void forgetEarlierModelCalls() {
    SharedWireMock.server().resetAll();
  }

  @Test
  void shouldRecordEveryScenarioAndReplayIt() {
    // given
    anthropic.stubConversation(everyScenario());
    var scenarios = RecordedScenarios.in(directory);
    var recorder = new ModelReplyRecorder(SharedWireMock.baseUrl(), scenarios, TODAY);
    var missed = recorder.record(List.of(), KEY);

    // when
    var problems = new RecordingReplay(scenarios).problems(KEY);

    // then
    assertThat(missed).isEmpty();
    assertThat(scenarios.recordings())
        .extracting(ModelRecording::model, ModelRecording::recordedAt)
        .containsOnly(tuple("claude-opus-5-5", TODAY));
    assertThat(problems)
        .isEqualTo(scenarios.ids().stream().collect(toMap(identity(), id -> List.<String>of())));
  }

  @Test
  void shouldKeepTheEarlierRecordingAndGoOnWhenARunMissesItsOutcome(CapturedOutput output)
      throws IOException {
    // given
    var earlier = Files.writeString(directory.resolve("concept-read.json"), "earlier");
    anthropic.stubConversation(
        Stream.concat(
                Stream.of(
                    notFound("toolu_1", "The wind"),
                    episodeReply("Nothing was hard.", "Go on.", "wind")),
                FACT_REMEMBERED.stream())
            .toArray(String[]::new));
    var recorder =
        new ModelReplyRecorder(SharedWireMock.baseUrl(), RecordedScenarios.in(directory), TODAY);

    // when
    var missed = recorder.record(List.of("concept-read", "fact-remembered"), KEY);

    // then
    assertThat(missed).containsExactly("concept-read");
    assertThat(earlier).hasContent("earlier");
    assertThat(directory.resolve("fact-remembered.json")).exists();
    assertThat(output).contains("problems [step 1 NOT_FOUND, not ANSWERED]");
  }

  @Test
  void shouldAskNothingMoreAboveTheCap() {
    // given
    anthropic.stubConversation(everyScenario());
    var all = RecordedScenarios.in(directory);
    var scenarios =
        new RecordedScenarios(
            new ScenarioSet(new BigDecimal("0.0001"), BigDecimal.ONE, all.set().scenarios()),
            directory);
    var recorder = new ModelReplyRecorder(SharedWireMock.baseUrl(), scenarios, TODAY);

    // when
    var missed = recorder.record(List.of("concept-read", "answer-marked"), KEY);

    // then
    assertThat(missed).containsExactly("concept-read", "answer-marked");
    assertThat(anthropic.messageRequests()).hasSize(2);
    assertThat(directory).isEmptyDirectory();
  }

  @Test
  void shouldAskNothingForAnUnknownScenario() {
    // given
    var recorder =
        new ModelReplyRecorder(SharedWireMock.baseUrl(), RecordedScenarios.in(directory), TODAY);

    // when / then
    assertThatThrownBy(() -> recorder.record(List.of("offer"), KEY))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldFailAReplayOfAnotherModelThanThePinnedOne() {
    // given
    ModelRecordings.write(
        directory,
        ModelRecording.of(
            "concept-read",
            "",
            TODAY,
            RecordedReplyFixtures.replies(
                CONCEPT_READ.stream()
                    .map(reply -> reply.replace("claude-opus-5-5", "claude-sonnet-5-5"))
                    .toArray(String[]::new))));

    // when
    var problems = new RecordingReplay(RecordedScenarios.in(directory)).problems(KEY);

    // then
    assertThat(problems.get("concept-read"))
        .containsOnly("a reply came from \"claude-sonnet-5-5\", not the pinned claude-opus-5-5");
  }

  @Test
  void shouldFailAReplayWithAnotherNumberOfRequests() {
    // given
    ModelRecordings.write(
        directory,
        ModelRecording.of(
            "concept-read",
            "",
            TODAY,
            RecordedReplyFixtures.replies(
                Stream.concat(CONCEPT_READ.stream(), Stream.of(read("toolu_9", "wind")))
                    .toArray(String[]::new))));

    // when
    var problems = new RecordingReplay(RecordedScenarios.in(directory)).problems(KEY);

    // then
    assertThat(problems)
        .containsExactlyEntriesOf(
            Map.of("concept-read", List.of("model requests: recorded 4, now 3")));
  }
}
