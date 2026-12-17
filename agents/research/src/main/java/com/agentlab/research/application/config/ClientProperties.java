package com.agentlab.research.application.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("application.clients")
public record ClientProperties(Client frankfurter, Wikipedia wikipedia) {

  public record Client(String url, Duration connectTimeout, Duration readTimeout) {}

  public record Wikipedia(
      String url,
      Duration connectTimeout,
      Duration readTimeout,
      String userAgent,
      int searchLimit) {}
}
