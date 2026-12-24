package com.agentlab.regulation.application.config;

import java.nio.file.Path;

import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("regulation.corpus")
public record CorpusProperties(@NotNull Path directory, @NotNull Path localDirectory) {}
