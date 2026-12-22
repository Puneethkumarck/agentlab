package com.agentlab.regulation.application.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.regulation.application.config.AnswerProperties.OneSearch;
import com.agentlab.regulation.application.config.AnswerProperties.Prompt;
import com.agentlab.regulation.application.config.AnswerProperties.Run;
import com.agentlab.regulation.application.config.AnswerProperties.Tools;
import com.agentlab.regulation.application.config.AnswerProperties.Variant;

import java.time.Duration;
import java.util.Map;
import java.util.stream.Stream;

import jakarta.validation.Validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class AnswerPropertiesTest {

  private static final Prompt PROMPT =
      new Prompt(
          Map.of(Variant.ONE_SEARCH, "v3", Variant.SEARCH, "v1", Variant.GRAPH, "v2"), "v1", "v1");
  private static final Tools TOOLS = new Tools(4_000, 8, 200);
  private static final OneSearch ONE_SEARCH = new OneSearch(20);
  private static final Run RUN = new Run(10, 60_000, Duration.ofSeconds(120));

  @ParameterizedTest
  @CsvSource({"ONE_SEARCH, v3", "SEARCH, v1", "GRAPH, v2", "LANGGRAPH, v2"})
  void shouldGiveEachVariantItsPrompt(Variant variant, String version) {
    // when
    var properties = new AnswerProperties(variant, PROMPT, TOOLS, ONE_SEARCH, RUN);

    // then
    assertThat(properties.systemVersion()).isEqualTo(version);
  }

  @Test
  void shouldNeedNoPromptForLangGraph() {
    // given
    var validator = Validation.buildDefaultValidatorFactory().getValidator();

    // when
    var violations =
        validator.validate(new AnswerProperties(Variant.LANGGRAPH, PROMPT, TOOLS, ONE_SEARCH, RUN));

    // then
    assertThat(violations).isEmpty();
  }

  @ParameterizedTest
  @MethodSource
  void shouldRefuseSettingsWithAMissingGroup(AnswerProperties properties, String missing) {
    // given
    var validator = Validation.buildDefaultValidatorFactory().getValidator();

    // when
    var violations = validator.validate(properties);

    // then
    assertThat(violations)
        .extracting(violation -> violation.getPropertyPath().toString())
        .containsExactly(missing);
  }

  static Stream<Arguments> shouldRefuseSettingsWithAMissingGroup() {
    return Stream.of(
        arguments(new AnswerProperties(Variant.GRAPH, null, TOOLS, ONE_SEARCH, RUN), "prompt"),
        arguments(
            new AnswerProperties(
                Variant.GRAPH,
                new Prompt(
                    Map.of(Variant.ONE_SEARCH, "v3", Variant.SEARCH, "v1", Variant.GRAPH, " "),
                    "v1",
                    "v1"),
                TOOLS,
                ONE_SEARCH,
                RUN),
            "prompt.systemVersions[GRAPH].<map value>"),
        arguments(
            new AnswerProperties(
                Variant.GRAPH,
                new Prompt(Map.of(Variant.SEARCH, "v1", Variant.GRAPH, "v2"), "v1", "v1"),
                TOOLS,
                ONE_SEARCH,
                RUN),
            "prompt.complete"),
        arguments(
            new AnswerProperties(
                Variant.LANGGRAPH,
                new Prompt(
                    Map.of(
                        Variant.ONE_SEARCH, "v3",
                        Variant.SEARCH, "v1",
                        Variant.GRAPH, "v2",
                        Variant.LANGGRAPH, "v1"),
                    "v1",
                    "v1"),
                TOOLS,
                ONE_SEARCH,
                RUN),
            "prompt.complete"),
        arguments(new AnswerProperties(null, PROMPT, TOOLS, ONE_SEARCH, RUN), "variant"),
        arguments(new AnswerProperties(Variant.GRAPH, PROMPT, null, ONE_SEARCH, RUN), "tools"),
        arguments(new AnswerProperties(Variant.GRAPH, PROMPT, TOOLS, ONE_SEARCH, null), "run"),
        arguments(new AnswerProperties(Variant.GRAPH, PROMPT, TOOLS, null, RUN), "oneSearch"),
        arguments(
            new AnswerProperties(Variant.GRAPH, PROMPT, TOOLS, new OneSearch(0), RUN),
            "oneSearch.provisions"),
        arguments(
            new AnswerProperties(Variant.GRAPH, PROMPT, TOOLS, new OneSearch(21), RUN),
            "oneSearch.provisions"));
  }
}
