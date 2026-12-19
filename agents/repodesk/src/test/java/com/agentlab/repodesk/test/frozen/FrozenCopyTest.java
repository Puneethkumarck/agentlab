package com.agentlab.repodesk.test.frozen;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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

  @ParameterizedTest
  @CsvSource({
    "agents/repodesk/evals/README.md, true",
    "agents/repodesk/src/test/java/com/agentlab/repodesk/test/frozen/CopyScanTest.java, true",
    "openspec/changes/archive/2026-12-19-repodesk-frozen-copy/specs/a/spec.md, true",
    "openspec/specs/repodesk-frozen-copy/spec.md, true",
    "agents/repodesk/README.md, false",
    "agents/research/evals/results.md, false"
  })
  void shouldLeaveOutWhatTellsTheAgentAboutTheCopy(String path, boolean expected) {
    // when
    var leftOut = FrozenCopyCommand.isLeftOut(path);

    // then
    assertThat(leftOut).isEqualTo(expected);
  }

  @Test
  void shouldLeaveOutTheFolderWithTheExpectedAnswers() {
    // when
    var paths = SAVED.copy().files().keySet();

    // then
    assertThat(paths).contains("AGENTS.md").noneMatch(FrozenCopyCommand::isLeftOut);
  }

  @Test
  void shouldNotHoldTheInventedIssueItself() {
    // when
    var issues = SAVED.copy().project().issues();

    // then
    assertThat(issues).noneMatch(issue -> issue.get("number").equals(9001));
  }
}
