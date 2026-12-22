package com.agentlab.coach.domain.review;

import com.agentlab.coach.domain.session.Learner;

import lombok.Builder;

import java.time.Instant;

@Builder(toBuilder = true)
public record Review(Learner learner, String question, int number, Rating rating, Instant at) {}
