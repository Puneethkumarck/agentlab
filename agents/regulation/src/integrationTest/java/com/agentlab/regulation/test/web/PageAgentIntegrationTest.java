package com.agentlab.regulation.test.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

class PageAgentIntegrationTest {

  @Test
  @Timeout(value = 1, unit = TimeUnit.MINUTES)
  void shouldEndWithAnErrorBeforeItStartsAnythingWhenItFindsAKey(@TempDir Path folder)
      throws Exception {
    // given
    var printed = folder.resolve("printed.txt");
    var program =
        new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp",
                System.getProperty("java.class.path"),
                PageAgent.class.getName(),
                "no-such.jar",
                "ANTHROPIC_API_KEY",
                "NVIDIA_API_KEY")
            .redirectErrorStream(true)
            .redirectOutput(printed.toFile());
    program.environment().put("NVIDIA_API_KEY", "made-up-value");

    // when
    var exitCode = program.start().waitFor();

    // then
    assertThat(exitCode).isEqualTo(1);
    assertThat(printed)
        .content()
        .contains("unset NVIDIA_API_KEY")
        .doesNotContain("made-up-value", "testcontainers", "READY");
  }
}
