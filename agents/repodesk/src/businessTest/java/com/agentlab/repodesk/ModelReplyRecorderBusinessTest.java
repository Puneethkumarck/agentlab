package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.uses;
import static com.agentlab.repodesk.test.recording.RecordedScenario.CODE_QUESTION;
import static com.agentlab.repodesk.test.recording.RecordedScenario.NOT_FOUND;
import static com.agentlab.repodesk.test.recording.RecordedScenario.SCREENED_CHAT;
import static com.agentlab.repodesk.test.recording.RecordedScenario.SCREENED_QUESTION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.repodesk.test.recording.ModelReplyRecorder;
import com.agentlab.repodesk.test.recording.RecordedScenario;
import com.agentlab.repodesk.test.recording.ScenarioFiles;
import com.agentlab.repodesk.test.typesafe.JevStubs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class ModelReplyRecorderBusinessTest {

  private static final String LIMITS = "src/main/java/com/acme/shop/CheckoutLimits.java";
  private static final String REFUNDS = "docs/adr/0001-refunds-by-hand.md";
  private static final LocalDate TODAY = LocalDate.parse("2026-12-20");
  private static final String CLAUDE_KEY = "--spring.ai.anthropic.api-key=test-key-not-real";
  private static final String JEV_KEY =
      "--application.clients.typesafe.api-key=" + JevStubs.API_KEY;

  @TempDir private Path directory;

  private final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());
  private final JevStubs jev = new JevStubs(SharedWireMock.server());

  @BeforeEach
  void resetModels() {
    SharedWireMock.server().resetAll();
  }

  @Test
  void shouldRecordTheRepliesOfBothModels() {
    // given
    anthropic.stubConversation(
        readsFile(LIMITS),
        answers("At most 40 items.", "`MAX_ITEMS` sets it.", 1),
        uses(
            "github_actions_list",
            Map.of("method", "list_workflow_runs", "resource_id", "check.yml")),
        answers("Yes, its last check failed.", "I cannot see why.", 1),
        readsFile(REFUNDS),
        answers("A wrong refund costs more than the wait.", "The record says so.", 1),
        findsNothing("loyalty points"),
        readsFile(LIMITS),
        answers("At most 40 items.", "`MAX_ITEMS` sets it.", 1));
    jev.decidesAbout("items fit", "answer");
    jev.decidesAbout("lunch", "ignore");
    var files = new ScenarioFiles(directory);
    var recorder =
        new ModelReplyRecorder(SharedWireMock.baseUrl(), SharedWireMock.baseUrl(), files, TODAY);

    // when
    var missed = recorder.record(RecordedScenario.named(), CLAUDE_KEY, JEV_KEY);

    // then
    assertThat(missed).isEmpty();
    assertThat(files.recorded()).containsExactly(RecordedScenario.values());
    assertThat(directory.toFile().list())
        .containsExactlyInAnyOrderElementsOf(
            Arrays.stream(RecordedScenario.values())
                .flatMap(scenario -> scenario.fileNames().stream())
                .toList());
    assertThat(files.answer(SCREENED_QUESTION).orElseThrow())
        .extracting(
            ModelRecording::scenario,
            ModelRecording::question,
            ModelRecording::model,
            ModelRecording::recordedAt,
            recording -> recording.replies().size())
        .containsExactly(
            "screened-question", SCREENED_QUESTION.text(), "claude-opus-5-5", TODAY, 2);
    assertThat(files.screening(SCREENED_CHAT).orElseThrow())
        .extracting(ModelRecording::scenario, ModelRecording::model)
        .containsExactly("screened-chat-screening", "jev-1.16.0");
  }

  @Test
  void shouldKeepTheEarlierRecordingAndGoOnWhenARunEndsOtherwise(CapturedOutput output)
      throws IOException {
    // given
    var earlier = Files.writeString(directory.resolve("code-question.json"), "earlier");
    anthropic.stubConversation(findsNothing("a limit"), findsNothing("loyalty points"));
    var recorder =
        new ModelReplyRecorder(
            SharedWireMock.baseUrl(),
            SharedWireMock.baseUrl(),
            new ScenarioFiles(directory),
            TODAY);

    // when
    var missed = recorder.record(List.of(CODE_QUESTION, NOT_FOUND), CLAUDE_KEY);

    // then
    assertThat(missed).containsExactly("code-question");
    assertThat(earlier).hasContent("earlier");
    assertThat(directory.resolve("not-found.json")).exists();
    assertThat(output).contains("Not recorded code-question: no \"40\" in the reply: I could not");
  }

  @Test
  void shouldAskForTheKeyOfTheScreeningBeforeAnyModelCall() {
    // given
    var recorder =
        new ModelReplyRecorder(
            SharedWireMock.baseUrl(),
            SharedWireMock.baseUrl(),
            new ScenarioFiles(directory),
            TODAY);

    // when / then
    assertThatThrownBy(() -> recorder.record(RecordedScenario.named(), CLAUDE_KEY))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Nothing recorded: set TYPESAFE_API_KEY to record a screened scenario");
    assertThat(anthropic.messageRequests()).isEmpty();
  }
}
