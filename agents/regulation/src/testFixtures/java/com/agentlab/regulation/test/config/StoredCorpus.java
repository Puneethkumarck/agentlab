package com.agentlab.regulation.test.config;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.postgres.TestDatabase;

import lombok.NoArgsConstructor;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

@NoArgsConstructor(access = PRIVATE)
public final class StoredCorpus {

  public static void deleteFrom(TestDatabase database) {
    JdbcClient.create(
            new DriverManagerDataSource(database.url(), database.username(), database.password()))
        .sql("DELETE FROM regulation.corpus")
        .update();
  }
}
