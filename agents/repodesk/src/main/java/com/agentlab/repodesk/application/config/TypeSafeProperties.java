package com.agentlab.repodesk.application.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("application.clients.typesafe")
public record TypeSafeProperties(
    String url,
    String apiKey,
    Duration connectTimeout,
    Duration readTimeout,
    int maxRetries,
    Duration retryDelay,
    Duration retryTimeout) {

  public boolean hasApiKey() {
    return !apiKey.isBlank();
  }

  @Override
  public String toString() {
    return "TypeSafeProperties[url=" + url + ", hasApiKey=" + hasApiKey() + "]";
  }
}
