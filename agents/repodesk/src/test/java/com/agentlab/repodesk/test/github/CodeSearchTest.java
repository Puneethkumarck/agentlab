package com.agentlab.repodesk.test.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CodeSearchTest {

  private static final Map<String, String> FILES =
      Map.of(
          "docs/limits.md", "The step limit is 10.\nA limit for each step.",
          "src/StopRules.java", "class StopRules {\n  int maxSteps;\n}",
          "src/run/application.yml", "run:\n  max-steps: 10",
          "src/runner/Other.java", "class Other {} // StopRules, StopRules and max steps");

  private final CodeSearch search = new CodeSearch("acme/shop");

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "stoprules | src/runner/Other.java,src/StopRules.java",
        "StopRules maxSteps | src/StopRules.java",
        "max-steps | src/run/application.yml,src/runner/Other.java",
        "\"step limit\" | docs/limits.md",
        "\"limit step\" | ''",
        "Rules | ''",
        "steps path:src/run | src/run/application.yml",
        "StopRules language:java | src/runner/Other.java,src/StopRules.java",
        "steps extension:yml | src/run/application.yml",
        "steps filename:application.yml | src/run/application.yml",
        "steps filename:APP | src/run/application.yml",
        "StopRules -path:src/runner | src/StopRules.java",
        "StopRules -steps | src/StopRules.java",
        "StopRules NOT steps in:file | src/StopRules.java",
        "repo:acme/shop StopRules -\"max steps\" | src/StopRules.java",
        "repo:acme/other StopRules | ''"
      })
  void shouldFindFilesAsGitHubDescribesItsCodeSearch(String query, String expected) {
    // when
    var found = search.find(FILES, query);

    // then
    assertThat(found.stream().map(item -> item.get("path").toString()))
        .containsExactlyElementsOf(expected.isEmpty() ? List.of() : List.of(expected.split(",")));
  }

  @Test
  void shouldShowThePassageThatMatched() {
    // given
    var expected =
        Map.<String, Object>of(
            "path",
            "src/run/application.yml",
            "repository",
            "acme/shop",
            "text_matches",
            List.of(Map.of("fragment", "run:\n  max-steps: 10")));

    // when
    var found = search.find(FILES, "max-steps extension:yml");

    // then
    assertThat(found).containsExactly(expected);
  }

  @ParameterizedTest
  @CsvSource({
    "symbol:StopRules, symbol",
    "language:cobol x, language:cobol",
    "StopRules in:path, in:path",
    "StopRules OR steps, OR"
  })
  void shouldRefuseAQualifierItDoesNotKnow(String query, String named) {
    // when/then
    assertThatThrownBy(() -> search.find(FILES, query))
        .isInstanceOf(UnknownQualifierException.class)
        .hasMessage("failed to search: \"" + named + "\" is not supported");
  }
}
