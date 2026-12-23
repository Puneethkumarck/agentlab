package com.agentlab.newsdesk.infrastructure.db;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.NewsdeskIntegrationTest;

import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SchemaIntegrationTest extends NewsdeskIntegrationTest {

  private static final String TABLES =
      """
      SELECT table_schema || '.' || table_name AS name FROM information_schema.tables
      WHERE table_schema NOT IN ('pg_catalog', 'information_schema')
      """;

  @Autowired private DSLContext sql;

  @Test
  void shouldKeepItsOwnTablesApartFromTheCheckpoints() {
    // when
    var tables = sql.fetch(TABLES).getValues("name", String.class);

    // then
    assertThat(tables)
        .containsExactlyInAnyOrder(
            "newsdesk.stored_digest",
            "newsdesk.digest_message",
            "newsdesk.shedlock",
            "newsdesk.daily_message_attempt",
            "newsdesk.digest_request_count",
            "newsdesk.newsdesk_schema_history",
            "agentlab_checkpoints.run_claim",
            "agentlab_checkpoints.stage_checkpoint",
            "agentlab_checkpoints.checkpoint_schema_history");
  }
}
