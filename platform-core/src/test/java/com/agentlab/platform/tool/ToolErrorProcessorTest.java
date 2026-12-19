package com.agentlab.platform.tool;

import static com.agentlab.platform.tool.ToolFixtures.toolError;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.tool.ToolFixtures.MissingException;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.execution.ToolExecutionException;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

class ToolErrorProcessorTest {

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
    var result = toolError(processor.process(new ToolExecutionException(LOOKUP, failure)));

    // then
    assertThat(result)
        .isEqualTo(ToolError.of("AGL-TST-0101", "blank title", "Correct the argument."));
  }

  @Test
  void shouldUseTheFirstMatchingRuleAcrossRuleBeans() {
    // given
    var failure = new MissingException("no page Atlantis");

    // when
    var result = toolError(processor.process(new ToolExecutionException(LOOKUP, failure)));

    // then
    assertThat(result).isEqualTo(ToolError.of("AGL-TST-0102", "no page Atlantis", "Search first."));
  }

  @Test
  void shouldMaskPiiInExceptionMessage() {
    // given
    var failure = new MissingException("No place matches jane@example.com, +351 21 123 4567");

    // when
    var result = toolError(processor.process(new ToolExecutionException(LOOKUP, failure)));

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
    var result = toolError(processor.process(new ToolExecutionException(LOOKUP, failure)));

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
    var result = toolError(processor.process(new ToolExecutionException(LOOKUP, failure)));

    // then
    assertThat(result).isEqualTo(ToolError.of("AGL-TST-0101", "", "Correct the argument."));
  }

  static Stream<Arguments> failuresThatRepeatText() {
    return Stream.of(
        Arguments.of(new MissingException("the words of a query"), "AGL-TST-0102", "Missing"),
        Arguments.of(
            new IllegalStateException("the words of a query"),
            "AGL-TST-0107",
            "IllegalStateException"));
  }

  @ParameterizedTest
  @MethodSource("failuresThatRepeatText")
  @ExtendWith(OutputCaptureExtension.class)
  void shouldLogTheToolTheCodeAndTheTypeButNotTheMessage(
      RuntimeException failure, String code, String type, CapturedOutput output) {
    // when
    processor.process(new ToolExecutionException(LOOKUP, failure));

    // then
    assertThat(output.getAll())
        .contains("lookup", code, type)
        .doesNotContain("the words of a query");
  }
}
