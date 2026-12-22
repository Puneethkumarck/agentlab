package com.agentlab.coach.api.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.jspecify.annotations.Nullable;

public record SendTurnRequest(
    @NotBlank @Size(max = 2_000) @Pattern(regexp = NO_NUL, message = NUL_MESSAGE) String message,
    @Nullable @Size(max = 12_000) @Pattern(regexp = NO_NUL, message = NUL_MESSAGE) String material) {

  private static final String NO_NUL = "[^\\x00]*";
  private static final String NUL_MESSAGE = "must not contain a NUL character";
}
