package com.agentlab.repodesk.infrastructure.db;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.AgentIntegrationTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;

class SchemaIntegrationTest extends AgentIntegrationTest {

  private static final String TABLES =
      """
      SELECT table_schema || '.' || table_name AS name FROM information_schema.tables
      WHERE table_schema NOT IN ('pg_catalog', 'information_schema')
      """;

  @Autowired private DataSource dataSource;
  @Autowired private DSLContext sql;

  @Test
  void shouldLeaveRoomForTheTablesOfAnotherOwner(@TempDir Path migrations) throws IOException {
    // given
    Files.writeString(migrations.resolve("V1__other.sql"), "CREATE TABLE other (id int);");
    var other =
        Flyway.configure()
            .dataSource(dataSource)
            .locations("filesystem:" + migrations)
            .defaultSchema("other_owner")
            .table("other_schema_history")
            .load();

    // when
    other.migrate();

    // then
    assertThat(sql.fetch(TABLES).getValues("name", String.class))
        .containsExactlyInAnyOrder(
            "repodesk.delivery",
            "repodesk.spending",
            "repodesk.cap_notice",
            "repodesk.feedback",
            "repodesk.repodesk_schema_history",
            "other_owner.other",
            "other_owner.other_schema_history");
  }
}
