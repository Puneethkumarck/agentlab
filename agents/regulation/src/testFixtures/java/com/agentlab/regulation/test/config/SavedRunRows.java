package com.agentlab.regulation.test.config;

import com.agentlab.platform.test.postgres.TestDatabase;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

public final class SavedRunRows {

  private final JdbcClient database;

  public SavedRunRows(TestDatabase database) {
    this.database =
        JdbcClient.create(
            new DriverManagerDataSource(database.url(), database.username(), database.password()));
  }

  public List<String> stepsOf(String id) {
    return database
        .sql(
            """
            SELECT step.node_id
            FROM regulation.lg4jcheckpoint step
            JOIN regulation.lg4jthread run ON run.thread_id = step.thread_id
            WHERE run.thread_name = ?
            ORDER BY step.saved_at
            """)
        .param(id)
        .query(String.class)
        .list();
  }

  public int runs() {
    return database.sql("SELECT count(*) FROM regulation.saved_run").query(Integer.class).single();
  }

  public List<String> schemasWithTablesOfTheLibrary() {
    return database
        .sql(
            """
            SELECT table_schema || '.' || table_name
            FROM information_schema.tables
            WHERE table_name LIKE 'lg4j%'
            ORDER BY table_name
            """)
        .query(String.class)
        .list();
  }

  public List<String> indexesMadeByTheLibrary() {
    return database
        .sql("SELECT indexname FROM pg_indexes WHERE indexname LIKE 'idx_lg4j%'")
        .query(String.class)
        .list();
  }

  public void makeUnreadable(String id) {
    database
        .sql(
            """
            UPDATE regulation.lg4jcheckpoint SET state_data = 'AAAA'
            WHERE thread_id = (SELECT thread_id FROM regulation.lg4jthread WHERE thread_name = ?)
            """)
        .param(id)
        .update();
  }

  public void leaveHeld(String id, int secondsLeft) {
    database
        .sql(
            """
            UPDATE regulation.saved_run
            SET held_by = gen_random_uuid(), held_until = now() + ? * interval '1 second'
            WHERE id = ?
            """)
        .param(secondsLeft)
        .param(id)
        .update();
  }

  public int secondsHeld(String id) {
    return database
        .sql(
            "SELECT extract(epoch FROM held_until - now())::int FROM regulation.saved_run WHERE id = ?")
        .param(id)
        .query(Integer.class)
        .single();
  }

  public void letTheLeaseRunOut(String id) {
    database
        .sql("UPDATE regulation.saved_run SET held_until = now() WHERE id = ?")
        .param(id)
        .update();
  }

  public void breakOffBeforeSaving(String step) {
    database
        .sql(
            """
            CREATE FUNCTION regulation.break_off() RETURNS trigger LANGUAGE plpgsql AS
            $$ BEGIN RAISE EXCEPTION 'broken off'; END $$;
            CREATE TRIGGER break_off BEFORE INSERT ON regulation.lg4jcheckpoint
            FOR EACH ROW WHEN (NEW.node_id = '%s') EXECUTE FUNCTION regulation.break_off()
            """
                .formatted(step))
        .update();
  }

  public void saveAgain() {
    database.sql("DROP FUNCTION regulation.break_off() CASCADE").update();
  }
}
