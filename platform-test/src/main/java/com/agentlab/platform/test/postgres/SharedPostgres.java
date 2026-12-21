package com.agentlab.platform.test.postgres;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;

import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@NoArgsConstructor(access = PRIVATE)
public final class SharedPostgres {

  public static final String IMAGE = "pgvector/pgvector:pg18";

  private static final AtomicInteger DATABASES = new AtomicInteger();
  private static final PostgreSQLContainer SERVER = start();

  public static TestDatabase newDatabase() {
    var name = "test_" + DATABASES.incrementAndGet();
    run("CREATE DATABASE " + name);
    return new TestDatabase(
        SERVER.getHost(),
        SERVER.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT),
        name,
        SERVER.getUsername(),
        SERVER.getPassword());
  }

  public static OwnDatabase forThisProgram() {
    return new OwnDatabase(newDatabase(), SERVER::stop);
  }

  public static void disconnect(TestDatabase database) {
    run("ALTER DATABASE " + database.name() + " WITH ALLOW_CONNECTIONS false");
    run(
        "SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = '"
            + database.name()
            + "'");
  }

  public static void reconnect(TestDatabase database) {
    run("ALTER DATABASE " + database.name() + " WITH ALLOW_CONNECTIONS true");
  }

  private static void run(String sql) {
    try (var connection =
            DriverManager.getConnection(
                SERVER.getJdbcUrl(), SERVER.getUsername(), SERVER.getPassword());
        var statement = connection.createStatement()) {
      statement.execute(sql);
    } catch (SQLException failure) {
      throw new IllegalStateException("The test Postgres refused a statement", failure);
    }
  }

  private static PostgreSQLContainer start() {
    var server =
        new PostgreSQLContainer(DockerImageName.parse(IMAGE).asCompatibleSubstituteFor("postgres"));
    server.start();
    return server;
  }
}
