package com.agentlab.newsdesk.application.config;

import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("application.schedule.send-daily-digest")
public record DailyDigestProperties(@NotNull LocalTime notBefore, @Positive int maxAttempts) {}
