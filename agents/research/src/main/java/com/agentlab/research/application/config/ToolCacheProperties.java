package com.agentlab.research.application.config;

import java.time.Duration;
import java.util.Map;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("application.cache")
public record ToolCacheProperties(@NotEmpty Map<String, Spec> specs) {
  public record Spec(
      @NotNull Duration ttl,
      @Nullable @Positive Long maximumSize,
      @Nullable @Positive Long maximumTextChars) {}
}
