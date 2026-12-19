package com.agentlab.teamqa;

import static com.agentlab.teamqa.test.TestUtils.stringConstants;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.teamqa.application.controller.ErrorCodes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class ErrorCodesDocumentedTest {

  private static final Pattern CODE = Pattern.compile("id=\"agl-tmq-(\\d{4})\"");

  @Test
  void shouldDocumentExactlyTheErrorCodesTheAgentLogs() throws IOException {
    // given
    var logged = stringConstants(ErrorCodes.class).sorted().toList();

    // when
    var documented =
        CODE.matcher(Files.readString(Path.of("ERRORS.md")))
            .results()
            .map(match -> "AGL-TMQ-" + match.group(1))
            .toList();

    // then
    assertThat(documented).isEqualTo(logged);
  }
}
