package com.agentlab.research.infrastructure.engine;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.domain.exceptions.ExchangeRateNotFoundException;
import com.agentlab.research.domain.exceptions.FrankfurterClientException;
import com.agentlab.research.domain.exceptions.FrankfurterResponseException;
import com.agentlab.research.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.research.domain.exceptions.UnknownCurrencyException;
import com.agentlab.research.domain.exceptions.WikipediaPageNotFoundException;
import com.agentlab.research.domain.exceptions.WikipediaServerException;

import tools.jackson.databind.json.JsonMapper;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.execution.ToolExecutionException;

class ToolErrorProcessorTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final ToolDefinition WIKI_PAGE =
      ToolDefinition.builder().name("wiki_page").description("d").inputSchema("{}").build();

  private final ToolErrorProcessor processor = new ToolErrorProcessor();

  static Stream<Arguments> failures() {
    return Stream.of(
        Arguments.of(InvalidToolArgumentException.blank("title"), "AGL-RES-0101"),
        Arguments.of(UnknownCurrencyException.forCode("XBT"), "AGL-RES-0101"),
        Arguments.of(WikipediaPageNotFoundException.forTitle("Atlantis"), "AGL-RES-0102"),
        Arguments.of(ExchangeRateNotFoundException.forPair(NOK_EUR), "AGL-RES-0102"),
        Arguments.of(
            WikipediaServerException.of("page", new IllegalStateException("x")), "AGL-RES-0103"),
        Arguments.of(FrankfurterClientException.of(NOK_EUR, 422), "AGL-RES-0104"),
        Arguments.of(
            FrankfurterResponseException.unexpectedResponse(NOK_EUR, "no rate date"),
            "AGL-RES-0105"));
  }

  @ParameterizedTest
  @MethodSource("failures")
  void shouldReturnCodedErrorWithExceptionMessage(RuntimeException failure, String code) {
    // when
    var result = read(processor.process(new ToolExecutionException(WIKI_PAGE, failure)));

    // then
    assertThat(result.error().code()).isEqualTo(code);
    assertThat(result.error().message()).isEqualTo(failure.getMessage());
    assertThat(result.error().fix()).isNotBlank();
  }

  @Test
  void shouldHideMessageOfUnexpectedFailure() {
    // given
    var failure = new IllegalStateException("internal detail");

    // when
    var result = read(processor.process(new ToolExecutionException(WIKI_PAGE, failure)));

    // then
    assertThat(result)
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0107",
                "The wiki_page tool failed",
                "Check the arguments against the tool's schema; do not retry the same call."));
  }

  private static ToolError read(String json) {
    return JSON.readValue(json, ToolError.class);
  }
}
