package com.agentlab.newsdesk.test.recording;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.NOTHING_IN_SCOPE;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ORDINARY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.QUIET;
import static com.agentlab.platform.test.recording.RecordingFixtures.reply;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.ModelRecordings;
import com.agentlab.platform.test.recording.StageRequest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScenarioRecorderTest {

  private static final LocalDate TODAY = LocalDate.parse("2026-12-19");
  private static final RecordedRun NOT_FOUND =
      new RecordedRun(
          new DigestRun.NotFound(RunId.random()),
          List.of(new StageRequest("digest", "items=1,2")),
          List.of(reply(endTurn(NOTHING_IN_SCOPE))));

  @TempDir private Path directory;

  @Test
  void shouldWriteTheRepliesOfARunThatReachedItsOutcome() {
    // when
    var problems =
        new ScenarioRecorder(directory, "claude-opus-5-5").record(QUIET, NOT_FOUND, TODAY);

    // then
    assertThat(problems).isEmpty();
    assertThat(ModelRecordings.load(directory.resolve("quiet.json")))
        .isEqualTo(
            ModelRecording.of(
                "quiet", QUIET.question(), TODAY, NOT_FOUND.requests(), NOT_FOUND.replies()));
  }

  @Test
  void shouldKeepTheEarlierRecordingWhenTheOutcomeIsWrong() throws IOException {
    // given
    var earlier = Files.writeString(directory.resolve("ordinary.json"), "earlier");

    // when
    var problems =
        new ScenarioRecorder(directory, "claude-opus-5-5").record(ORDINARY, NOT_FOUND, TODAY);

    // then
    assertThat(problems).containsExactly("outcome: expected ANSWERED, got NOT_FOUND");
    assertThat(earlier).hasContent("earlier");
  }
}
