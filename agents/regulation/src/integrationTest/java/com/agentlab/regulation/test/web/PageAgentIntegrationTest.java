package com.agentlab.regulation.test.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class PageAgentIntegrationTest {

  @Test
  @Timeout(value = 1, unit = TimeUnit.MINUTES)
  void shouldEndWithAnErrorBeforeItStartsAnythingWhenItFindsAKey() throws Exception {
    // given
    var program =
        new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp",
                System.getProperty("java.class.path"),
                PageAgent.class.getName(),
                "no-such.jar",
                "ANTHROPIC_API_KEY",
                "NVIDIA_API_KEY")
            .redirectErrorStream(true);
    program.environment().put("NVIDIA_API_KEY", "made-up-value");

    // when
    var launcher = program.start();
    var printed = new String(launcher.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

    // then
    assertThat(launcher.waitFor()).isEqualTo(1);
    assertThat(printed)
        .contains("unset NVIDIA_API_KEY")
        .doesNotContain("made-up-value", "testcontainers", "READY");
  }
}
