package com.agentlab.coach.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record FinalAnswerArguments(
    @JsonPropertyDescription(
            "Your reply to the learner, in plain words. Leave it out with notFound")
        @Nullable String reply,
    @JsonPropertyDescription(
            "The IDs of the concepts whose notes the reply rests on. Empty when it says nothing"
                + " about the subject")
        @Nullable List<@Nullable String> concepts,
    @JsonPropertyDescription(
            "Only when the course covers nothing of what the learner asks: what it does not cover,"
                + " in a few words. Then give no reply and no concepts")
        @Nullable String notFound,
    @JsonPropertyDescription(
            "What the message says about the learner that later sessions should know. Empty in most"
                + " turns, at most five")
        @Nullable List<@Nullable ProposalArguments> memories) {}
