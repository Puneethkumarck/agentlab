package com.agentlab.regulation.api.model;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.jspecify.annotations.Nullable;

public record SearchRequest(
    @NotBlank @Size(max = 400) String words,
    @Nullable @Size(max = 20) List<@NotBlank String> acts) {}
