package com.agentlab.coach.api.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnswerQuestionRequest(
    @Min(1) int asking, @NotBlank @Size(max = 2_000) String answer) {}
