package com.agentlab.coach.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import org.jspecify.annotations.Nullable;

public record ProposalArguments(
    @JsonPropertyDescription(
            "fact: what is true about the learner, such as their work, goal or time to study."
                + " preference: how they like to be taught")
        @Nullable String kind,
    @JsonPropertyDescription(
            "One short sentence about the learner that makes sense without the message, at most 200"
                + " characters")
        @Nullable String statement,
    @JsonPropertyDescription(
            "The learner's words in this turn's message that say it, copied letter by letter")
        @Nullable String quote,
    @JsonPropertyDescription(
            "The id of the memory that is no longer true because of this one, such as m2. Leave it"
                + " out when none is")
        @Nullable String replaces) {}
