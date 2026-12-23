package com.agentlab.regulation.test.savedruns;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.test.savedruns.PrintedCommand.Program;

import org.junit.jupiter.api.Test;

class PrintedCommandTest {

  @Test
  void shouldLeaveOutOnlyTheWarningsOfTheEmbeddingLibrary() {
    // given
    var program =
        new Program(
            0,
            "",
            """
            \u001B[0;93m2026-12-23 21:42:18 [W:onnxruntime:ort-java, device_discovery.cc:164] GPU device discovery failed\u001B[m
            Exception in thread "main"
            """);

    // when
    var complaints = program.complaintsOfOurs();

    // then
    assertThat(complaints).containsExactly("Exception in thread \"main\"");
  }
}
