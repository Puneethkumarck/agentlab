package com.agentlab.regulation.test.config;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.postgres.SharedPostgres;

import lombok.NoArgsConstructor;

import org.springframework.test.context.DynamicPropertyRegistry;

@NoArgsConstructor(access = PRIVATE)
public final class TestProperties {

  public static void register(DynamicPropertyRegistry registry) {
    SharedPostgres.newDatabase()
        .settings()
        .forEach((name, value) -> registry.add(name, () -> value));
    registry.add("regulation.corpus.directory", () -> "src/testFixtures/corpus");
  }
}
