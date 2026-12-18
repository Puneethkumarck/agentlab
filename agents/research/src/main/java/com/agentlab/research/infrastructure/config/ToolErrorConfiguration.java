package com.agentlab.research.infrastructure.config;

import static com.agentlab.research.infrastructure.engine.ResearchToolErrors.CODES;

import com.agentlab.platform.tool.ToolErrorCodes;
import com.agentlab.platform.tool.ToolErrorRule;
import com.agentlab.platform.tool.ToolErrorRules;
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

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ToolErrorConfiguration {

  public static final ToolErrorRules RULES =
      new ToolErrorRules(
          List.of(
              new ToolErrorRule(
                  List.of(InvalidToolArgumentException.class, UnknownCurrencyException.class),
                  CODES.invalidArgument(),
                  "Correct the argument and call the tool again."),
              new ToolErrorRule(
                  List.of(WikipediaPageNotFoundException.class),
                  CODES.notFound(),
                  "Call wiki_search and read a title it returns."),
              new ToolErrorRule(
                  List.of(PlaceNotFoundException.class),
                  CODES.notFound(),
                  "Check the spelling, or add the country after a comma, as in Paris, FR."),
              new ToolErrorRule(
                  List.of(ExchangeRateNotFoundException.class),
                  CODES.notFound(),
                  "The European Central Bank publishes no rate for this pair or date; do not retry"
                      + " it."),
              new ToolErrorRule(
                  List.of(
                      WikipediaServerException.class,
                      FrankfurterServerException.class,
                      OpenMeteoServerException.class),
                  CODES.sourceUnavailable(),
                  "The source is down after retries. Do not call it again with the same"
                      + " arguments."),
              new ToolErrorRule(
                  List.of(
                      WikipediaClientException.class,
                      FrankfurterClientException.class,
                      OpenMeteoClientException.class),
                  CODES.sourceRejected(),
                  "Change the arguments before calling the tool again."),
              new ToolErrorRule(
                  List.of(
                      WikipediaResponseException.class,
                      FrankfurterResponseException.class,
                      OpenMeteoResponseException.class),
                  CODES.unusableResponse(),
                  "The source answered with something unusable. Do not retry the same call.")));

  @Bean
  ToolErrorCodes toolErrorCodes() {
    return CODES;
  }

  @Bean
  ToolErrorRules researchToolErrorRules() {
    return RULES;
  }
}
