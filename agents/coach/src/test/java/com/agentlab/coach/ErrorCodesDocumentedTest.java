package com.agentlab.coach;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.application.controller.ErrorCodes;
import com.agentlab.platform.run.RunOutcome;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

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
    var ofOutcomes =
        Stream.of(RunOutcome.values()).map(ErrorCodes.CODES::of).flatMap(Optional::stream);
    var ofErrors =
        Stream.of(
            ErrorCodes.MODEL_UNAVAILABLE,
            ErrorCodes.INVALID_REQUEST,
            ErrorCodes.INTERNAL_ERROR,
            ErrorCodes.CONCEPT_NOT_FOUND,
            ErrorCodes.SESSION_NOT_FOUND,
            ErrorCodes.SESSION_ALREADY_OPEN,
            ErrorCodes.SESSION_CLOSED,
            ErrorCodes.TURN_IN_PROGRESS,
            ErrorCodes.TURN_NOT_FOUND,
            ErrorCodes.MEMORY_NOT_FOUND,
            ErrorCodes.QUESTION_NOT_FOUND,
            ErrorCodes.QUESTION_ALREADY_ANSWERED,
            ErrorCodes.QUESTION_NOT_ASKED);
    assertThat(documented)
        .containsExactlyElementsOf(Stream.concat(ofOutcomes, ofErrors).sorted().toList());
  }
}
