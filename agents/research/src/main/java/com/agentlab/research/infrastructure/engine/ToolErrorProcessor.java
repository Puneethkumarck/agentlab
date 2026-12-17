package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.masking.PiiMasker;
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

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Objects;

import org.springframework.ai.tool.execution.ToolExecutionException;
import org.springframework.ai.tool.execution.ToolExecutionExceptionProcessor;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ToolErrorProcessor implements ToolExecutionExceptionProcessor {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private static final List<Rule> RULES =
      List.of(
          new Rule(
              List.of(InvalidToolArgumentException.class, UnknownCurrencyException.class),
              ToolErrorCodes.INVALID_ARGUMENT,
              "Correct the argument and call the tool again."),
          new Rule(
              List.of(WikipediaPageNotFoundException.class),
              ToolErrorCodes.NOT_FOUND,
              "Call wiki_search and read a title it returns."),
          new Rule(
              List.of(PlaceNotFoundException.class),
              ToolErrorCodes.NOT_FOUND,
              "Check the spelling, or add the country after a comma, as in Paris, FR."),
          new Rule(
              List.of(ExchangeRateNotFoundException.class),
              ToolErrorCodes.NOT_FOUND,
              "The European Central Bank publishes no rate for this pair or date; do not retry it."),
          new Rule(
              List.of(
                  WikipediaServerException.class,
                  FrankfurterServerException.class,
                  OpenMeteoServerException.class),
              ToolErrorCodes.SOURCE_UNAVAILABLE,
              "The source is down after retries. Do not call it again with the same arguments."),
          new Rule(
              List.of(
                  WikipediaClientException.class,
                  FrankfurterClientException.class,
                  OpenMeteoClientException.class),
              ToolErrorCodes.SOURCE_REJECTED,
              "Change the arguments before calling the tool again."),
          new Rule(
              List.of(
                  WikipediaResponseException.class,
                  FrankfurterResponseException.class,
                  OpenMeteoResponseException.class),
              ToolErrorCodes.UNUSABLE_RESPONSE,
              "The source answered with something unusable. Do not retry the same call."));

  @Override
  public String process(ToolExecutionException exception) {
    var tool = exception.getToolDefinition().name();
    var cause = exception.getCause();
    var error =
        RULES.stream()
            .filter(rule -> rule.matches(cause))
            .findFirst()
            .map(rule ->
                ToolError.of(
                    rule.code(),
                    PiiMasker.mask(Objects.requireNonNullElse(cause.getMessage(), "")),
                    rule.fix()))
            .orElse(null);
    if (error == null) {
      log.warn("Unexpected tool failure tool={} code={}", tool, ToolErrorCodes.FAILED, cause);
      error =
          ToolError.of(
              ToolErrorCodes.FAILED,
              "The " + tool + " tool failed",
              "Check the arguments against the tool's schema; do not retry the same call.");
    } else {
      log.info(
          "Tool error tool={} code={} message={}", tool, error.error().code(), cause.getMessage());
    }
    return JSON.writeValueAsString(error);
  }

  private record Rule(List<Class<? extends RuntimeException>> types, String code, String fix) {

    boolean matches(Throwable cause) {
      return types.stream().anyMatch(type -> type.isInstance(cause));
    }
  }
}
