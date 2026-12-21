package com.agentlab.repodesk.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

import org.jspecify.annotations.Nullable;

@JsonPropertyOrder({"kind", "plain", "details", "table", "diagram", "sources", "notFound"})
public record FinalAnswerArguments(
    @JsonPropertyDescription(
            "What the question mainly asks for: status, problem, code or explanation")
        @Nullable String kind,
    @JsonPropertyDescription("The answer in one to three plain sentences anyone can follow")
        @Nullable String plain,
    @JsonPropertyDescription("What fits the kind of the answer, beside the plain part")
        @Nullable String details,
    @JsonPropertyDescription(
            "Only for the status or a comparison of three or more things with the same fields")
        @Nullable TableArguments table,
    @JsonPropertyDescription("Only to show a flow, or how parts connect, as boxes and arrows")
        @Nullable DiagramArguments diagram,
    @JsonPropertyDescription("The source numbers, from tool results, that the answer rests on")
        @Nullable List<Integer> sources,
    @JsonPropertyDescription(
            "Only when the sources do not hold the answer: what is missing, in a few words. Then"
                + " leave the other fields empty.")
        @Nullable String notFound) {

  @JsonPropertyOrder({"columns", "rows"})
  public record TableArguments(
      @JsonPropertyDescription("2 to 4 column names") @Nullable List<@Nullable String> columns,
      @JsonPropertyDescription("3 to 10 rows, each with one cell of plain text for each column")
          @Nullable List<@Nullable List<@Nullable String>> rows) {}

  @JsonPropertyOrder({"boxes", "arrows"})
  public record DiagramArguments(
      @JsonPropertyDescription("2 to 8 names of boxes, each at most 30 characters")
          @Nullable List<@Nullable String> boxes,
      @JsonPropertyDescription("1 to 10 arrows between these boxes")
          @Nullable List<@Nullable ArrowArguments> arrows) {}

  @JsonPropertyOrder({"from", "to", "label"})
  public record ArrowArguments(
      @JsonPropertyDescription("The name of the box it starts at") @Nullable String from,
      @JsonPropertyDescription("The name of the box it points to") @Nullable String to,
      @JsonPropertyDescription("At most 20 characters, or empty") @Nullable String label) {}
}
