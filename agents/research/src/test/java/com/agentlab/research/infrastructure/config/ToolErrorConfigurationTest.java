package com.agentlab.research.infrastructure.config;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.tool.ToolError;
import com.agentlab.platform.tool.ToolErrorProcessor;
import com.agentlab.research.domain.exceptions.ExchangeRateNotFoundException;
import com.agentlab.research.domain.exceptions.FrankfurterClientException;
import com.agentlab.research.domain.exceptions.FrankfurterResponseException;
import com.agentlab.research.domain.exceptions.FrankfurterServerException;
import com.agentlab.research.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.research.domain.exceptions.OpenMeteoClientException;
import com.agentlab.research.domain.exceptions.OpenMeteoResponseException;
import com.agentlab.research.domain.exceptions.OpenMeteoServerException;
import com.agentlab.research.domain.exceptions.PlaceNotFoundException;
import com.agentlab.research.domain.exceptions.UnknownCurrencyException;
import com.agentlab.research.domain.exceptions.WikipediaClientException;
import com.agentlab.research.domain.exceptions.WikipediaPageNotFoundException;
import com.agentlab.research.domain.exceptions.WikipediaResponseException;
import com.agentlab.research.domain.exceptions.WikipediaServerException;
import com.agentlab.research.infrastructure.engine.ResearchToolErrors;

import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.execution.ToolExecutionException;

class ToolErrorConfigurationTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final ToolDefinition WIKI_PAGE =
      ToolDefinition.builder().name("wiki_page").description("d").inputSchema("{}").build();
  private static final String CORRECT = "Correct the argument and call the tool again.";
  private static final String DOWN =
      "The source is down after retries. Do not call it again with the same arguments.";
  private static final String REJECTED = "Change the arguments before calling the tool again.";
  private static final String UNUSABLE =
      "The source answered with something unusable. Do not retry the same call.";

  private final ToolErrorProcessor processor =
      new ToolErrorProcessor(ResearchToolErrors.CODES, List.of(ToolErrorConfiguration.RULES));

  static Stream<Arguments> failures() {
    var cause = new IllegalStateException("x");
    return Stream.of(
        Arguments.of(InvalidToolArgumentException.blank("title"), "AGL-RES-0101", CORRECT),
        Arguments.of(UnknownCurrencyException.forCode("XBT"), "AGL-RES-0101", CORRECT),
        Arguments.of(
            WikipediaPageNotFoundException.forTitle("Atlantis"),
            "AGL-RES-0102",
            "Call wiki_search and read a title it returns."),
        Arguments.of(
            ExchangeRateNotFoundException.forPair(NOK_EUR),
            "AGL-RES-0102",
            "The European Central Bank publishes no rate for this pair or date; do not retry it."),
        Arguments.of(
            PlaceNotFoundException.forPlace("Atlantis"),
            "AGL-RES-0102",
            "Check the spelling, or add the country after a comma, as in Paris, FR."),
        Arguments.of(OpenMeteoServerException.of("current", cause), "AGL-RES-0103", DOWN),
        Arguments.of(OpenMeteoClientException.of("archive", 400, null), "AGL-RES-0104", REJECTED),
        Arguments.of(
            OpenMeteoResponseException.unexpectedResponse("current", "missing current values"),
            "AGL-RES-0105",
            UNUSABLE),
        Arguments.of(
            InvalidToolArgumentException.dateOutOfRange(
                LocalDate.parse("1900-01-01"),
                LocalDate.parse("1940-01-01"),
                LocalDate.parse("2027-01-02")),
            "AGL-RES-0101",
            CORRECT),
        Arguments.of(WikipediaServerException.of("page", cause), "AGL-RES-0103", DOWN),
        Arguments.of(FrankfurterServerException.of(NOK_EUR, cause), "AGL-RES-0103", DOWN),
        Arguments.of(WikipediaClientException.of("page", 400), "AGL-RES-0104", REJECTED),
        Arguments.of(FrankfurterClientException.of(NOK_EUR, 422), "AGL-RES-0104", REJECTED),
        Arguments.of(
            WikipediaResponseException.unexpectedResponse("page", "no page"),
            "AGL-RES-0105",
            UNUSABLE),
        Arguments.of(
            FrankfurterResponseException.unexpectedResponse(NOK_EUR, "no rate date"),
            "AGL-RES-0105",
            UNUSABLE));
  }

  @ParameterizedTest
  @MethodSource("failures")
  void shouldReturnCodedErrorWithExceptionMessage(
      RuntimeException failure, String code, String fix) {
    // when
    var result = read(processor.process(new ToolExecutionException(WIKI_PAGE, failure)));

    // then
    assertThat(result).isEqualTo(ToolError.of(code, failure.getMessage(), fix));
  }

  @Test
  void shouldMaskPiiInExceptionMessage() {
    // given
    var failure = PlaceNotFoundException.forPlace("jane@example.com, +351 21 123 4567");

    // when
    var result = read(processor.process(new ToolExecutionException(WIKI_PAGE, failure)));

    // then
    assertThat(result)
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0102",
                "No place matches [EMAIL], [PHONE]",
                "Check the spelling, or add the country after a comma, as in Paris, FR."));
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
