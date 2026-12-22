package com.agentlab.coach.domain.session;

import com.agentlab.platform.run.RunId;

import lombok.Builder;

import java.time.Instant;

@Builder(toBuilder = true)
public record Turn(int number, RunId runId, Instant at, LearnerMessage message, CoachReply reply) {}
