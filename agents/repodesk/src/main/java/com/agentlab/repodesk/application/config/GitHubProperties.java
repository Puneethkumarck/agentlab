package com.agentlab.repodesk.application.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("application.clients.github")
public record GitHubProperties(
    String url, String token, Duration connectTimeout, Duration readTimeout) {

  @Override
  public String toString() {
    return "GitHubProperties[url=" + url + ", hasToken=" + !token.isBlank() + "]";
  }
}
