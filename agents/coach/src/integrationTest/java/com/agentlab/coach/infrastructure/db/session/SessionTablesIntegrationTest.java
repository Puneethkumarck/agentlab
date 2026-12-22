package com.agentlab.coach.infrastructure.db.session;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.CoachIntegrationTest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class SessionTablesIntegrationTest extends CoachIntegrationTest {

  private static final String LIBRARY_SQL =
      "org/springframework/ai/session/jdbc/schema-postgresql.sql";
  private static final String STRUCTURE =
      """
      SELECT line FROM (
        SELECT concat_ws(' ', 'column', table_name, ordinal_position, column_name, data_type,
            character_maximum_length, is_nullable, column_default, is_identity,
            identity_generation) AS line
        FROM information_schema.columns
        WHERE table_schema = {0} AND table_name LIKE 'ai_session%'
        UNION ALL
        SELECT concat_ws(' ', 'constraint', tables.relname, conname,
            replace(pg_get_constraintdef(pg_constraint.oid), {0} || '.', ''))
        FROM pg_constraint JOIN pg_class tables ON tables.oid = conrelid
        WHERE connamespace = {0}::regnamespace AND tables.relname LIKE 'ai_session%'
        UNION ALL
        SELECT concat_ws(' ', 'index', replace(indexdef, {0} || '.', ''))
        FROM pg_indexes WHERE schemaname = {0} AND tablename LIKE 'ai_session%'
      ) AS structure ORDER BY line
      """;

  @Autowired private DSLContext sql;

  @Test
  void shouldMakeTheTablesThatTheLibraryMakes() throws IOException {
    // given
    var library = new ClassPathResource(LIBRARY_SQL).getContentAsString(StandardCharsets.UTF_8);
    sql.execute("CREATE SCHEMA library");
    sql.execute("SET LOCAL search_path TO library");
    sql.execute(library);

    // when
    var ours = sql.fetch(STRUCTURE, "coach").getValues("line", String.class);
    var theirs = sql.fetch(STRUCTURE, "library").getValues("line", String.class);

    // then
    assertThat(ours).hasSizeGreaterThan(20).isEqualTo(theirs);
  }
}
