package com.agentlab.regulation.api.model;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.jspecify.annotations.Nullable;

public record AskQuestionRequest(
    @NotBlank @Size(max = 2_000) String question,
    @Nullable @Size(max = 20) List<@NotBlank @Size(max = 40) String> acts,
    @Nullable @Pattern(
            regexp = "[A-Za-z0-9_-]{1,64}",
            message = "must be 1 to 64 letters, digits, hyphens or underscores")
        String savedRunId) {}
