package com.agentlab.newsdesk.api.model;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

import org.jspecify.annotations.Nullable;

public record DigestRequest(
    @NotNull LocalDate date, @Nullable String variant, @Nullable Boolean fresh) {}
