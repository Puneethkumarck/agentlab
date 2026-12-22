package com.agentlab.coach.application.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("coach.episode")
public record EpisodeProperties(@NotBlank String promptVersion, TurnProperties.@NotNull Run run) {}
