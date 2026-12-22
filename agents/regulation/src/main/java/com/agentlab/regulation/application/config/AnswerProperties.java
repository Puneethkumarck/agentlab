package com.agentlab.regulation.application.config;

import com.agentlab.platform.run.RunBudget;
import com.agentlab.regulation.domain.answer.LookupSizes;
import com.agentlab.regulation.domain.search.SearchQuery;

import java.time.Duration;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("regulation")
public record AnswerProperties(
    @NotNull Variant variant,
    @NotNull @Valid Prompt prompt,
    @NotNull Tools tools,
    @NotNull @Valid OneSearch oneSearch,
    @NotNull Run run) {

  public enum Variant {
    ONE_SEARCH,
    SEARCH,
    GRAPH,
    LANGGRAPH;

    private static final Set<Variant> WITH_OWN_PROMPT = EnumSet.of(ONE_SEARCH, SEARCH, GRAPH);

    private Variant prompted() {
      return this == LANGGRAPH ? GRAPH : this;
    }
  }

  public String systemVersion() {
    return prompt.systemVersions().get(variant.prompted());
  }

  public record Prompt(
      Map<Variant, @NotBlank String> systemVersions,
      @NotBlank String questionVersion,
      @NotBlank String provisionsVersion) {

    public Prompt {
      var ordered = new EnumMap<Variant, String>(Variant.class);
      ordered.putAll(systemVersions);
      systemVersions = Collections.unmodifiableMap(ordered);
    }

    @AssertTrue public boolean isComplete() {
      return systemVersions.keySet().containsAll(Variant.WITH_OWN_PROMPT);
    }
  }

  public record Tools(int resultMaxChars, int searchResults, int shortenedChars) {

    public Tools {
      new LookupSizes(resultMaxChars, searchResults, shortenedChars);
    }

    public LookupSizes sizes() {
      return new LookupSizes(resultMaxChars, searchResults, shortenedChars);
    }
  }

  public record OneSearch(@Min(1) @Max(SearchQuery.DEFAULT_LIMIT) int provisions) {}

  public record Run(int maxSteps, long tokenBudget, Duration timeout) {

    public Run {
      new RunBudget(maxSteps, tokenBudget, timeout);
    }

    public RunBudget budget() {
      return new RunBudget(maxSteps, tokenBudget, timeout);
    }
  }
}
