package com.agentlab.coach.api.model;

import static com.agentlab.coach.api.model.PlainText.NO_NUL;
import static com.agentlab.coach.api.model.PlainText.NUL_MESSAGE;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AnswerQuestionRequest(
    @Min(1) int asking,
    @NotBlank @Size(max = 2_000) @Pattern(regexp = NO_NUL, message = NUL_MESSAGE) String answer) {}
