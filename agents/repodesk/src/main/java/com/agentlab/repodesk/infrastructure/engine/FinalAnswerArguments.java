package com.agentlab.repodesk.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

import org.jspecify.annotations.Nullable;

@JsonPropertyOrder({"kind", "plain", "details", "sources", "notFound"})
public record FinalAnswerArguments(
    @JsonPropertyDescription(
            "What the question mainly asks for: status, problem, code or explanation")
        @Nullable String kind,
    @JsonPropertyDescription("The answer in one to three plain sentences anyone can follow")
        @Nullable String plain,
    @JsonPropertyDescription("What fits the kind of the answer, beside the plain part")
        @Nullable String details,
    @JsonPropertyDescription("The source numbers, from tool results, that the answer rests on")
        @Nullable List<Integer> sources,
    @JsonPropertyDescription(
            "Only when the sources do not hold the answer: what is missing, in a few words. Then"
                + " leave the other fields empty.")
        @Nullable String notFound) {}
