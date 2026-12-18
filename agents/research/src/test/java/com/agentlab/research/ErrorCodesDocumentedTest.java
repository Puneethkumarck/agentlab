package com.agentlab.research;

import static com.agentlab.research.infrastructure.engine.ResearchToolErrors.CODES;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.application.controller.ErrorCodes;
import com.agentlab.research.infrastructure.config.ToolErrorConfiguration;
import com.agentlab.research.infrastructure.engine.ResearchToolErrors;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class ErrorCodesDocumentedTest {

  private static final Pattern CODE = Pattern.compile("id=\"agl-res-(\\d{4})\"");

  @Test
  void shouldDocumentExactlyTheErrorCodesResearchSends() throws IOException {
    // given
    var sent =
        Stream.of(
                Stream.of(
                    CODES.invalidArgument(),
                    CODES.notFound(),
                    CODES.sourceUnavailable(),
                    CODES.sourceRejected(),
                    CODES.unusableResponse(),
                    CODES.unknownTool(),
                    CODES.failed(),
                    ResearchToolErrors.INVALID_FINAL_ANSWER),
                ToolErrorConfiguration.RULES.rules().stream().map(rule -> rule.code()),
                Stream.of(
                    ErrorCodes.INVALID_ANSWER,
                    ErrorCodes.MODEL_UNAVAILABLE,
                    ErrorCodes.INVALID_REQUEST,
                    ErrorCodes.INTERNAL_ERROR),
                Arrays.stream(RunOutcome.values())
                    .flatMap(outcome -> ErrorCodes.CODES.of(outcome).stream()))
            .flatMap(Function.identity())
            .distinct()
            .sorted()
            .toList();

    // when
    List<String> documented =
        CODE.matcher(Files.readString(Path.of("ERRORS.md")))
            .results()
            .map(match -> "AGL-RES-" + match.group(1))
            .toList();

    // then
    assertThat(documented).isEqualTo(sent);
  }
}
