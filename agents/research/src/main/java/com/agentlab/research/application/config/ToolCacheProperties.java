package com.agentlab.research.application.config;

import java.time.Duration;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("application.cache")
public record ToolCacheProperties(Map<String, Spec> specs) {

  public record Spec(Duration ttl, long maximumSize) {}
}
