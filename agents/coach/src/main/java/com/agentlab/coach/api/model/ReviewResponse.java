package com.agentlab.coach.api.model;

import lombok.Builder;

import java.time.Instant;

@Builder(toBuilder = true)
public record ReviewResponse(
    String question, int asking, String rating, Instant reviewedAt, Instant dueAt) {}
