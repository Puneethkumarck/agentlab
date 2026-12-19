package com.agentlab.newsdesk.application.config;

import java.nio.file.Path;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("newsdesk.corpus")
public record CorpusProperties(@NotNull Path directory, @Positive int teaserMaxChars) {}
