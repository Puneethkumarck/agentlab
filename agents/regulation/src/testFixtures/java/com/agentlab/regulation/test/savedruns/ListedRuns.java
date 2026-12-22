package com.agentlab.regulation.test.savedruns;

import com.agentlab.regulation.infrastructure.db.run.OutcomeJson;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

import org.springframework.jdbc.core.simple.JdbcClient;

final class ListedRuns {

  private final JdbcClient database;

  ListedRuns(DataSource database) {
    this.database = JdbcClient.create(database);
  }

  boolean canBeRead() {
    return database
        .sql(
            """
            SELECT count(*) > 0
            FROM information_schema.columns
            WHERE table_schema = 'regulation' AND table_name = 'saved_run' AND column_name = 'question'
            """)
        .query(Boolean.class)
        .single();
  }

  List<ListedRun> newestFirst() {
    return database
        .sql(
            """
            SELECT id, begun_at, question, acts, outcome, coalesce(held_until > now(), false) AS going
            FROM regulation.saved_run
            ORDER BY begun_at DESC, id
            """)
        .query((row, number) -> runOf(row))
        .list();
  }

  Optional<ListedRun> find(String id) {
    return newestFirst().stream().filter(run -> run.id().equals(id)).findFirst();
  }

  private static ListedRun runOf(ResultSet row) throws SQLException {
    var acts = row.getArray("acts");
    return new ListedRun(
        row.getString("id"),
        row.getObject("begun_at", OffsetDateTime.class).toInstant(),
        row.getString("question"),
        acts == null ? List.of() : List.of((String[]) acts.getArray()),
        Optional.ofNullable(row.getString("outcome")).map(OutcomeJson::read).orElse(null),
        row.getBoolean("going"));
  }
}
