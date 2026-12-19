package com.agentlab.newsdesk.application.config;

import jakarta.validation.constraints.NotBlank;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("newsdesk.prompts")
public record PromptProperties(
    @NotBlank String relevanceRule,
    @NotBlank String rankingRule,
    @NotBlank String baselineSystem,
    @NotBlank String newsDay,
    @NotBlank String newsItem) {}
