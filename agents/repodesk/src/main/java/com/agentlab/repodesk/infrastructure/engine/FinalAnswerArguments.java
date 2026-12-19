package com.agentlab.repodesk.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record FinalAnswerArguments(
    @JsonPropertyDescription("The answer in one to three plain sentences anyone can follow")
        @Nullable String plain,
    @JsonPropertyDescription("What a developer needs beside it: files, settings, values, reasons")
        @Nullable String details,
    @JsonPropertyDescription("The source numbers, from tool results, that the answer rests on")
        @Nullable List<Integer> sources,
    @JsonPropertyDescription(
            "Only when the sources do not hold the answer: what is missing, in a few words. Then"
                + " leave the other fields empty.")
        @Nullable String notFound) {}
