package com.agentlab.research;

import static com.agentlab.research.infrastructure.engine.ResearchToolErrors.CODES;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.infrastructure.config.ToolErrorConfiguration;
import com.agentlab.research.infrastructure.engine.ResearchToolErrors;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class ToolErrorsDocumentedTest {

  private static final Pattern TOOL_CODE = Pattern.compile("id=\"agl-res-0(1\\d\\d)\"");

  @Test
  void shouldDocumentExactlyTheToolErrorCodesResearchSends() throws IOException {
    // given
    var sent =
        Stream.concat(
                Stream.of(
                    CODES.invalidArgument(),
                    CODES.notFound(),
                    CODES.sourceUnavailable(),
                    CODES.sourceRejected(),
                    CODES.unusableResponse(),
                    CODES.unknownTool(),
                    CODES.failed(),
                    ResearchToolErrors.INVALID_FINAL_ANSWER),
                ToolErrorConfiguration.RULES.rules().stream().map(rule -> rule.code()))
            .distinct()
            .sorted()
            .toList();

    // when
    List<String> documented =
        TOOL_CODE
            .matcher(Files.readString(Path.of("ERRORS.md")))
            .results()
            .map(match -> "AGL-RES-0" + match.group(1))
            .toList();

    // then
    assertThat(documented).isEqualTo(sent);
  }
}
