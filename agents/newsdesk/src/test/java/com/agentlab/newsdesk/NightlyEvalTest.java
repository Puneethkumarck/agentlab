package com.agentlab.newsdesk;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class NightlyEvalTest {

  @Test
  void shouldLeaveTheNewsDeskOutOfTheNightlyEval() throws IOException {
    // when
    var workflow = Files.readString(Path.of("../../.github/workflows/eval.yml"));

    // then
    assertThat(workflow).contains(":agents:research:eval").doesNotContain("newsdesk");
  }
}
