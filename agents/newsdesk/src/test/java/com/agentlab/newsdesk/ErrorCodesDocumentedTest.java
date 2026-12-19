package com.agentlab.newsdesk;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.application.controller.ErrorCodes;
import com.agentlab.platform.run.RunOutcome;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class ErrorCodesDocumentedTest {

  private static final Pattern CODE = Pattern.compile("id=\"agl-nws-(\\d{4})\"");

  @Test
  void shouldDocumentExactlyTheErrorCodesTheNewsDeskSends() throws IOException {
    // given
    var sent =
        Stream.concat(
                Stream.of(
                    ErrorCodes.MODEL_UNAVAILABLE,
                    ErrorCodes.INVALID_REQUEST,
                    ErrorCodes.INTERNAL_ERROR,
                    ErrorCodes.NOT_CAPTURED,
                    ErrorCodes.NOT_READY,
                    ErrorCodes.TOO_MANY_GAPS,
                    ErrorCodes.UNKNOWN_VARIANT),
                Arrays.stream(RunOutcome.values())
                    .filter(outcome -> outcome != RunOutcome.STAGNATED)
                    .flatMap(outcome -> ErrorCodes.CODES.of(outcome).stream()))
            .sorted()
            .toList();

    // when
    var documented =
        CODE.matcher(Files.readString(Path.of("ERRORS.md")))
            .results()
            .map(match -> "AGL-NWS-" + match.group(1))
            .toList();

    // then
    assertThat(documented).isEqualTo(sent);
  }
}
