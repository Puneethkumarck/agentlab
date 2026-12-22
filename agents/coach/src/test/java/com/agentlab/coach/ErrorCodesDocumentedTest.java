package com.agentlab.coach;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.application.controller.ErrorCodes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class ErrorCodesDocumentedTest {

  private static final Pattern CODE = Pattern.compile("id=\"agl-coa-(\\d{4})\"");

  @Test
  void shouldDocumentExactlyTheErrorCodesTheAgentSends() throws IOException {
    // when
    var documented =
        CODE.matcher(Files.readString(Path.of("ERRORS.md")))
            .results()
            .map(match -> "AGL-COA-" + match.group(1))
            .toList();

    // then
    assertThat(documented)
        .containsExactly(
            ErrorCodes.INVALID_REQUEST, ErrorCodes.INTERNAL_ERROR, ErrorCodes.CONCEPT_NOT_FOUND);
  }
}
