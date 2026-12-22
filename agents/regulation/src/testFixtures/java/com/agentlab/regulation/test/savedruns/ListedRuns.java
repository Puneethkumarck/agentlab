package com.agentlab.regulation.test.savedruns;

import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.infrastructure.db.run.OutcomeJson;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.simple.JdbcClient;

@Slf4j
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
            WHERE table_schema = 'regulation' AND table_name = 'saved_run' AND column_name = 'branched_from'
            """)
        .query(Boolean.class)
        .single();
  }

  List<ListedRun> newestFirst() {
    return database
        .sql(
            """
            SELECT id, begun_at, question, acts, outcome, branched_from, branched_at,
                coalesce(held_until > now(), false) AS going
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
    var id = row.getString("id");
    var acts = row.getArray("acts");
    var saved = row.getString("outcome");
    var origin = row.getString("branched_from");
    var outcome = saved == null ? null : outcomeOf(id, saved);
    return new ListedRun(
        id,
        row.getObject("begun_at", OffsetDateTime.class).toInstant(),
        row.getString("question"),
        acts == null ? List.of() : List.of((String[]) acts.getArray()),
        saved == null ? stateWithoutOutcome(row.getBoolean("going")) : stateOf(outcome),
        outcome,
        origin == null ? null : new ListedRun.Origin(origin, row.getInt("branched_at")));
  }

  private static @Nullable AnswerRun outcomeOf(String id, String saved) {
    try {
      return OutcomeJson.read(saved);
    } catch (JacksonException failure) {
      log.warn("The outcome of the saved run {} cannot be read", id, failure);
      return null;
    }
  }

  private static String stateOf(@Nullable AnswerRun outcome) {
    return outcome == null ? ListedRun.UNREADABLE : outcome.outcome().name();
  }

  private static String stateWithoutOutcome(boolean isGoing) {
    return isGoing ? ListedRun.GOING : ListedRun.STOPPED;
  }
}
