package com.agentlab.coach.infrastructure.db;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.CoachIntegrationTest;

import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SchemaIntegrationTest extends CoachIntegrationTest {

  private static final String TABLES =
      """
      SELECT table_schema || '.' || table_name AS name FROM information_schema.tables
      WHERE table_schema NOT IN ('pg_catalog', 'information_schema') AND table_schema <> 'agentlab_checkpoints'
      ORDER BY name
      """;

  @Autowired private DSLContext sql;

  @Test
  void shouldKeepEveryTableInASchemaOfItsOwn() {
    // when
    var tables = sql.fetch(TABLES).getValues("name", String.class);

    // then
    assertThat(tables)
        .containsExactly(
            "coach.ai_session",
            "coach.ai_session_event",
            "coach.ai_session_index",
            "coach.asking",
            "coach.coach_schema_history",
            "coach.episode",
            "coach.learner_session",
            "coach.memory",
            "coach.review");
  }
}
