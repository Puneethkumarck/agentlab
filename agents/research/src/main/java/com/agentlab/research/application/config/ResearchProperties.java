package com.agentlab.research.application.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("research")
public record ResearchProperties(Model model, Prompt prompt, Frankfurter frankfurter) {

  public record Model(String provider, String id, int maxTokens, String effort) {}

  public record Prompt(String systemVersion, String questionVersion) {}

  public record Frankfurter(String baseUrl, Duration timeout) {}
}
