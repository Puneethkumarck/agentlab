package com.agentlab.coach.api.model;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder(toBuilder = true)
public record ReviewResponse(
    String question,
    int asking,
    String rating,
    boolean withHint,
    List<MadeResponse> made,
    List<String> missed,
    Instant reviewedAt,
    Instant dueAt) {

  public record MadeResponse(String keyPoint, String words) {}
}
