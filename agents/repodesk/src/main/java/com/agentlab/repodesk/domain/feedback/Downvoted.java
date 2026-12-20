package com.agentlab.repodesk.domain.feedback;

import com.agentlab.platform.run.RunId;

import java.time.Instant;

public record Downvoted(
    String channel,
    String thread,
    String reply,
    RunId run,
    Instant askedAt,
    Instant answeredAt,
    int people) {}
