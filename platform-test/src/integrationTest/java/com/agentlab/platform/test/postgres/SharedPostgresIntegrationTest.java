package com.agentlab.platform.test.postgres;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.DriverManager;
import java.sql.SQLException;

import org.junit.jupiter.api.Test;

class SharedPostgresIntegrationTest {

  @Test
  void shouldGiveEachCallerAnEmptyDatabaseOfItsOwn() throws SQLException {
    // given
    var first = SharedPostgres.newDatabase();
    var second = SharedPostgres.newDatabase();
    var tables = 0;
    try (var connection =
            DriverManager.getConnection(first.url(), first.username(), first.password());
        var statement = connection.createStatement()) {
      statement.execute("CREATE TABLE kept (id int)");
    }

    // when
    try (var connection =
        DriverManager.getConnection(second.url(), second.username(), second.password())) {
      tables = connection.getMetaData().getTables(null, "public", "%", null).next() ? 1 : 0;
    }

    // then
    assertThat(tables).isZero();
  }
}
