package com.agentlab.platform.tool;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.execution.ToolExecutionException;

class ToolErrorProcessorTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final ToolDefinition LOOKUP =
      ToolDefinition.builder().name("lookup").description("d").inputSchema("{}").build();
  private static final ToolErrorCodes CODES = new ToolErrorCodes("TST");

  private final ToolErrorProcessor processor =
      new ToolErrorProcessor(
          CODES,
          List.of(
              new ToolErrorRules(
                  List.of(
                      new ToolErrorRule(
                          List.of(MissingException.class), CODES.notFound(), "Search first."),
                      new ToolErrorRule(
                          List.of(IllegalArgumentException.class),
                          CODES.invalidArgument(),
                          "Correct the argument."))),
              new ToolErrorRules(
                  List.of(
                      new ToolErrorRule(
                          List.of(MissingException.class), CODES.code(150), "Never used.")))));

  @Test
  void shouldGiveTheCodeAndFixOfTheMatchingRule() {
    // given
    var failure = new IllegalArgumentException("blank title");

    // when
    var result = read(processor.process(new ToolExecutionException(LOOKUP, failure)));

    // then
    assertThat(result)
        .isEqualTo(ToolError.of("AGL-TST-0101", "blank title", "Correct the argument."));
  }

  @Test
  void shouldUseTheFirstMatchingRuleAcrossRuleBeans() {
    // given
    var failure = new MissingException("no page Atlantis");

    // when
    var result = read(processor.process(new ToolExecutionException(LOOKUP, failure)));

    // then
    assertThat(result).isEqualTo(ToolError.of("AGL-TST-0102", "no page Atlantis", "Search first."));
  }

  @Test
  void shouldMaskPiiInExceptionMessage() {
    // given
    var failure = new MissingException("No place matches jane@example.com, +351 21 123 4567");

    // when
    var result = read(processor.process(new ToolExecutionException(LOOKUP, failure)));

    // then
    assertThat(result)
        .isEqualTo(
            ToolError.of("AGL-TST-0102", "No place matches [EMAIL], [PHONE]", "Search first."));
  }

  @Test
  void shouldHideMessageOfUnexpectedFailure() {
    // given
    var failure = new IllegalStateException("internal detail");

    // when
    var result = read(processor.process(new ToolExecutionException(LOOKUP, failure)));

    // then
    assertThat(result)
        .isEqualTo(
            ToolError.of(
                "AGL-TST-0107",
                "The lookup tool failed",
                "Check the arguments against the tool's schema; do not retry the same call."));
  }

  @Test
  void shouldGiveAnEmptyMessageWhenTheExceptionHasNone() {
    // given
    var failure = new IllegalArgumentException();

    // when
    var result = read(processor.process(new ToolExecutionException(LOOKUP, failure)));

    // then
    assertThat(result).isEqualTo(ToolError.of("AGL-TST-0101", "", "Correct the argument."));
  }

  private static ToolError read(String json) {
    return JSON.readValue(json, ToolError.class);
  }

  static class MissingException extends RuntimeException {

    MissingException(String message) {
      super(message);
    }
  }
}
