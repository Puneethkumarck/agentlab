package com.agentlab.coach.api.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ForkSessionRequest(@NotNull @Positive Integer afterTurn) {}
