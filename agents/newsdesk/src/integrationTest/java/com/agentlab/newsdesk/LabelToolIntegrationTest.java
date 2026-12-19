package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.FixtureDays.DIRECTORY;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.FileSystemUtils;

class LabelToolIntegrationTest {

  private static final String SETTING = "newsdesk.corpus.directory";

  @TempDir private Path corpus;

  @BeforeEach
  void setUp() throws IOException {
    FileSystemUtils.copyRecursively(DIRECTORY.resolve("captures"), corpus.resolve("captures"));
    System.setProperty(SETTING, corpus.toString());
  }

  @AfterEach
  void tearDown() {
    System.clearProperty(SETTING);
  }

  @Test
  void shouldSucceedWhenASheetIsWritten() {
    // when
    var succeeded = LabelTool.run("write", "2026-02-24");

    // then
    assertThat(succeeded).isTrue();
    assertThat(corpus.resolve("labels/2026-02-24.csv")).exists();
  }

  @Test
  void shouldFailWhenTheSheetHasProblems() {
    // given
    LabelTool.run("write", "2026-02-24");

    // when
    var succeeded = LabelTool.run("check", "2026-02-24");

    // then
    assertThat(succeeded).isFalse();
  }
}
