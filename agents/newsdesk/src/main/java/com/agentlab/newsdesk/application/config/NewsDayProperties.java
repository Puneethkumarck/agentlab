package com.agentlab.newsdesk.application.config;

import java.math.BigDecimal;
import java.time.Duration;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("newsdesk.news-day")
public record NewsDayProperties(
    @NotNull @DurationMin(nanos = 0) Duration deadline,
    @NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal maxGapShare) {}
