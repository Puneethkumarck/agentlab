package com.agentlab.regulation.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

import org.jspecify.annotations.Nullable;

@JsonPropertyOrder({"claims", "notFound", "outsideAct"})
public record WrittenAnswer(
    @JsonPropertyDescription("The answer as separate statements, each with what it rests on")
        @Nullable List<@Nullable WrittenClaim> claims,
    @JsonPropertyDescription(
            "Only when the provisions do not answer the question or a part of it: that part in a"
                + " few words. Then give no claims.")
        @Nullable String notFound,
    @JsonPropertyDescription(
            "Only with notFound, and only when another law that is not held has the answer: that"
                + " law, as a provision you were given writes it")
        @Nullable String outsideAct) {

  @JsonPropertyOrder({"text", "citations"})
  public record WrittenClaim(
      @JsonPropertyDescription("One statement about the law, in plain words, without pinpoints")
          @Nullable String text,
      @JsonPropertyDescription("The addresses of the provisions that say so, such as act:12(3)(b)")
          @Nullable List<@Nullable String> citations) {}
}
