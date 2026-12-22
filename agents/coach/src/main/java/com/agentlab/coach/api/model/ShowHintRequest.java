package com.agentlab.coach.api.model;

import jakarta.validation.constraints.Min;

public record ShowHintRequest(@Min(1) int asking) {}
