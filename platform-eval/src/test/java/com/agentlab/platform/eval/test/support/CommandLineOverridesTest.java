package com.agentlab.platform.eval.test.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class CommandLineOverridesTest {

  @Test
  void shouldPutOverridesAheadOfTheCallersArguments() {
    // when
    var merged =
        CommandLineOverrides.merged(
            List.of("--server.port=0", "--application.clients.wikipedia.url=http://proxy"),
            new String[] {"--research.loop=hand-written"});

    // then
    assertThat(merged)
        .containsExactly(
            "--server.port=0",
            "--application.clients.wikipedia.url=http://proxy",
            "--research.loop=hand-written");
  }

  @Test
  void shouldLetTheCallersArgumentReplaceAnOverrideOfTheSameKey() {
    // when
    var merged =
        CommandLineOverrides.merged(
            List.of("--server.port=0", "--management.otlp.metrics.export.enabled=false"),
            new String[] {"--server.port=8085"});

    // then
    assertThat(merged)
        .containsExactly("--management.otlp.metrics.export.enabled=false", "--server.port=8085");
  }
}
