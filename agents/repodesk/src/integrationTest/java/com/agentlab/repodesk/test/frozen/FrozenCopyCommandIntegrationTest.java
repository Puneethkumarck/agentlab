package com.agentlab.repodesk.test.frozen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.repodesk.test.github.StandInGitHub;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FrozenCopyCommandIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-03-05T12:00:00Z");

  @TempDir private Path temporary;
  private Path evals;
  private SmallCheckout checkout;
  private StandInGitHub gitHub;
  private FrozenCopyCommand command;

  @BeforeEach
  void startGitHub() throws IOException {
    evals = Files.createDirectories(temporary.resolve("evals"));
    Files.writeString(evals.resolve("scan-allowed.txt"), "# nothing\n");
    checkout =
        SmallCheckout.in(temporary, Map.of("agents/repodesk/evals/answers.yaml", "answer: 42"));
    gitHub = StandInGitHub.serving(checkout.served());
    command =
        new FrozenCopyCommand(
            StandInGitHub.REPOSITORY,
            checkout.folder(),
            evals,
            gitHub.url(),
            StandInGitHub.TOKEN,
            Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @AfterEach
  void stopGitHub() {
    gitHub.close();
  }

  @Test
  void shouldSaveWhatTheServerHoldsWithoutTheEvalsFolder() {
    // given
    var served = checkout.served();

    // when
    command.take();

    // then
    var saved = FrozenCopy.load(evals);
    assertThat(saved.takenAt()).isEqualTo(NOW);
    assertThat(saved.copy()).usingRecursiveComparison().ignoringFields("project").isEqualTo(served);
    assertThat(saved.copy().project())
        .usingRecursiveComparison()
        .ignoringFieldsMatchingRegexes("changedFiles.*")
        .isEqualTo(served.project());
    assertThat(saved.copy().project().changedFiles().get("22"))
        .containsExactly(
            Map.of(
                "filename",
                "docs/adr/0001-refunds-by-hand.md",
                "status",
                "added",
                "additions",
                12,
                "deletions",
                3));
  }

  @Test
  void shouldSayWhatTheCopyIs() {
    // given
    var commit = checkout.served().commit();
    var expected = new FrozenCopy.About(StandInGitHub.REPOSITORY, commit, NOW, 5, 4, 4, 4, 6, 2);

    // when
    var about = command.take();

    // then
    assertThat(about).isEqualTo(expected);
  }

  @Test
  void shouldGiveTheSameBytesForTheSameContent() throws IOException {
    // given
    command.take();
    var first = Files.readAllBytes(evals.resolve("frozen-copy/copy.zip"));

    // when
    command.take();

    // then
    assertThat(evals.resolve("frozen-copy/copy.zip")).hasBinaryContent(first);
  }

  @Test
  void shouldKeepTheEarlierCopyWhenAnIssueIsAddedMeanwhile() throws IOException {
    // given
    command.take();
    var earlier = Files.readString(evals.resolve("frozen-copy/copy.json"));
    gitHub.duringNext("pull_request_read", () -> gitHub.addIssue(99, "New", "Just now"));

    // when/then
    assertThatThrownBy(command::take)
        .isInstanceOf(CopyFailedException.class)
        .hasMessage("issue 99 changed while GitHub was read; run it again");
    assertThat(evals.resolve("frozen-copy/copy.json")).hasContent(earlier);
  }

  @Test
  void shouldNameTheCallThatGitHubAnsweredWithAnError() {
    // given
    gitHub.refuseOnce("issue_read", "no such thing");

    // when/then
    assertThatThrownBy(command::take)
        .isInstanceOf(CopyFailedException.class)
        .hasMessageContaining("issue_read")
        .hasMessageContaining("no such thing");
    assertThat(evals.resolve("frozen-copy")).doesNotExist();
  }

  @Test
  void shouldNotTakeAFailedReadForAMissingPullRequest() {
    // given
    gitHub.refuseOnce("pull_request_read", "403 API rate limit exceeded");

    // when/then
    assertThatThrownBy(command::take)
        .isInstanceOf(CopyFailedException.class)
        .hasMessage(
            "GitHub answered pull_request_read for number 1 with an error: 403 API rate limit"
                + " exceeded");
  }

  @Test
  void shouldSaveNothingAndHideTheValueWhenAnIssueHoldsAKey() {
    // given
    gitHub.addIssue(99, "Help", "My key:\nsk-ant-abcdefgh12345678");

    // when/then
    assertThatThrownBy(command::take)
        .isInstanceOf(CopyFailedException.class)
        .hasMessage("the scan found\n  secret in issue 99 body, line 2");
    assertThat(evals.resolve("frozen-copy")).doesNotExist();
  }

  @Test
  void shouldNotStartWithoutAToken() {
    // given
    var withoutToken =
        new FrozenCopyCommand(
            StandInGitHub.REPOSITORY,
            checkout.folder(),
            evals,
            gitHub.url(),
            "",
            Clock.systemUTC());

    // when/then
    assertThatThrownBy(withoutToken::take)
        .isInstanceOf(CopyFailedException.class)
        .hasMessage("GITHUB_READ_TOKEN is not set");
  }
}
