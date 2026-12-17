package com.agentlab.research.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record FinalAnswerArguments(
    @JsonPropertyDescription("The answer to the question, in plain text") @Nullable String answer,
    @JsonPropertyDescription("The source numbers, from tool results, that support the answer")
        @Nullable List<Integer> citations,
    @JsonPropertyDescription(
            "Only when some part of the question cannot be answered from the tool results: that"
                + " part, in a few words. Then leave answer and citations empty.")
        @Nullable String notAnswerable) {}
