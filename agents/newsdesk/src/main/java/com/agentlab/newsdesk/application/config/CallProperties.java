package com.agentlab.newsdesk.application.config;

import jakarta.validation.constraints.Positive;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("newsdesk.calls")
public record CallProperties(@Positive int maxConcurrent) {}
