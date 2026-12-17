package com.agentlab.research.infrastructure.engine;

import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.FinalAnswer;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

public record FinalAnswerArguments(
    @JsonPropertyDescription("The answer to the question, in plain text") String answer,
    @JsonPropertyDescription("The source numbers, from tool results, that support the answer")
        List<Integer> citations) {

  FinalAnswer toFinalAnswer() {
    return new FinalAnswer(answer, citations.stream().map(Citation::new).toList());
  }
}
