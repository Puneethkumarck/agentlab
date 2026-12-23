package com.agentlab.regulation;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.application.controller.ErrorCodes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class ErrorCodesDocumentedTest {

  private static final Pattern CODE = Pattern.compile("id=\"agl-reg-(\\d{4})\"");

  @Test
  void shouldDocumentExactlyTheErrorCodesTheAgentSends() throws IOException {
    // when
    var documented =
        CODE.matcher(Files.readString(Path.of("ERRORS.md")))
            .results()
            .map(match -> "AGL-REG-" + match.group(1))
            .toList();

    // then
    var ofOutcomes =
        Stream.of(RunOutcome.values()).map(ErrorCodes.CODES::of).flatMap(Optional::stream);
    var ofErrors =
        Stream.of(
            ErrorCodes.MODEL_UNAVAILABLE,
            ErrorCodes.INVALID_REQUEST,
            ErrorCodes.INTERNAL_ERROR,
            ErrorCodes.UNKNOWN_ACT,
            ErrorCodes.SAVED_RUN_TAKEN,
            ErrorCodes.RUN_STILL_GOING,
            ErrorCodes.LAWS_NOT_LOADED);
    assertThat(documented)
        .containsExactlyElementsOf(Stream.concat(ofOutcomes, ofErrors).sorted().toList());
  }
}
