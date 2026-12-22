package com.agentlab.regulation.infrastructure.db;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.RegulationIntegrationTest;

import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SchemaIntegrationTest extends RegulationIntegrationTest {

  private static final String TABLES =
      """
      SELECT table_schema || '.' || table_name AS name FROM information_schema.tables
      WHERE table_schema NOT IN ('pg_catalog', 'information_schema') AND table_schema <> 'agentlab_checkpoints'
      """;

  @Autowired private DSLContext sql;

  @Test
  void shouldKeepEveryTableInASchemaOfItsOwn() {
    // when
    var tables = sql.fetch(TABLES).getValues("name", String.class);

    // then
    assertThat(tables)
        .containsExactlyInAnyOrder(
            "regulation.corpus",
            "regulation.act",
            "regulation.provision",
            "regulation.division",
            "regulation.division_article",
            "regulation.reference",
            "regulation.defined_term",
            "regulation.saved_run",
            "regulation.shedlock",
            "regulation.lg4jthread",
            "regulation.lg4jthreadtag",
            "regulation.lg4jcheckpoint",
            "regulation.regulation_schema_history");
  }
}
