package com.agentlab.repodesk.test.frozen;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;

import org.junit.jupiter.api.Test;

class FrozenCopyTest {

  private static final FrozenCopy SAVED = FrozenCopy.load(FrozenCopy.EVALS);

  @Test
  void shouldHoldNoSecretAndNoPersonalData() {
    // given
    var scan = CopyScan.allowing(FrozenCopy.EVALS.resolve("scan-allowed.txt"));

    // when
    var findings = scan.of(SAVED.withInventedIssues(FrozenCopy.EVALS));

    // then
    assertThat(findings).isEmpty();
  }

  @Test
  void shouldMatchWhatIsWrittenBesideIt() throws IOException {
    // given
    var beside = Files.readString(FrozenCopy.EVALS.resolve("frozen-copy/copy.json"));

    // when
    var about = JsonMapper.builder().build().readValue(beside, FrozenCopy.About.class);

    // then
    assertThat(about).isEqualTo(SAVED.about());
  }

  @Test
  void shouldLeaveOutTheFolderWithTheExpectedAnswers() {
    // when
    var paths = SAVED.copy().files().keySet();

    // then
    assertThat(paths)
        .contains("AGENTS.md")
        .noneMatch(path -> path.startsWith(FrozenCopyCommand.LEFT_OUT));
  }

  @Test
  void shouldNotHoldTheInventedIssueItself() {
    // when
    var issues = SAVED.copy().project().issues();

    // then
    assertThat(issues).noneMatch(issue -> issue.get("number").equals(9001));
  }
}
