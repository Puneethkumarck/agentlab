package com.agentlab.teamqa;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.teamqa.domain.exceptions.ErrorCodes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class ErrorCodesDocumentedTest {

  private static final Pattern CODE = Pattern.compile("id=\"agl-tmq-(\\d{4})\"");

  @Test
  void shouldDocumentExactlyTheErrorCodesTheAgentLogs() throws IOException {
    // given
    var logged =
        List.of(
            ErrorCodes.INTERNAL_ERROR,
            ErrorCodes.NOT_CONNECTED,
            ErrorCodes.REACTION_FAILED,
            ErrorCodes.REPLY_FAILED);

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
