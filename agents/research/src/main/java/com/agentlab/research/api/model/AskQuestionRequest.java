package com.agentlab.research.api.model;

import jakarta.validation.constraints.NotBlank;

public record AskQuestionRequest(@NotBlank String question) {}
