package com.agentlab.coach.api.model;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

public record NextQuestionResponse(
    @Nullable AskedQuestionResponse question, @Nullable Instant nextDueAt) {

  public record AskedQuestionResponse(String id, String concept, String text, int asking) {}
}
