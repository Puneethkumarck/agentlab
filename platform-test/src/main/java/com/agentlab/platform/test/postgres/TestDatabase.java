package com.agentlab.platform.test.postgres;

import java.util.Map;
import java.util.stream.Stream;

public record TestDatabase(String host, int port, String name, String username, String password) {

  public String url() {
    return "jdbc:postgresql://%s:%s/%s".formatted(host, Integer.toString(port), name);
  }

  public Map<String, String> settings() {
    return Map.of(
        "spring.datasource.url",
        url(),
        "spring.datasource.username",
        username,
        "spring.datasource.password",
        password,
        "spring.datasource.hikari.minimum-idle",
        "1",
        "spring.datasource.hikari.idle-timeout",
        "10000");
  }

  public Stream<String> arguments() {
    return settings().entrySet().stream()
        .map(setting -> "--" + setting.getKey() + "=" + setting.getValue());
  }
}
