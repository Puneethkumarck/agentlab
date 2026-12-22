package com.agentlab.regulation.test.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.agentlab.platform.test.postgres.TestDatabase;

import java.time.Duration;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

public final class SavedRunRows {

  private static final Duration PATIENCE = Duration.ofSeconds(10);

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

  public void makeOutcomeUnreadable(String id) {
    database
        .sql("UPDATE regulation.saved_run SET outcome = '{\"kind\":\"unheard-of\"}' WHERE id = ?")
        .param(id)
        .update();
  }

  public List<String> everything() {
    return database
        .sql(
            """
            SELECT run::text FROM regulation.saved_run run
            UNION ALL SELECT thread::text FROM regulation.lg4jthread thread
            UNION ALL SELECT step::text FROM regulation.lg4jcheckpoint step
            ORDER BY 1
            """)
        .query(String.class)
        .list();
  }

  public void sayVersions(String id, String versions) {
    database
        .sql("UPDATE regulation.saved_run SET versions = ? WHERE id = ?")
        .param(versions)
        .param(id)
        .update();
  }

  public void forgetTheQuestion(String id) {
    database
        .sql("UPDATE regulation.saved_run SET question = NULL, acts = NULL WHERE id = ?")
        .param(id)
        .update();
  }

  public List<String> everythingOf(String id) {
    return database
        .sql(
            """
            SELECT run::text FROM regulation.saved_run run WHERE id = :id
            UNION ALL
            SELECT step::text
            FROM regulation.lg4jcheckpoint step
            JOIN regulation.lg4jthread thread ON thread.thread_id = step.thread_id
            WHERE thread.thread_name = :id
            ORDER BY 1
            """)
        .param("id", id)
        .query(String.class)
        .list();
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

  public void add(String id, int daysOld) {
    database
        .sql(
            """
            INSERT INTO regulation.saved_run (id, question_hash, versions, begun_at)
            VALUES (?, '', '', now() - ? * interval '1 day')
            """)
        .param(id)
        .param(daysOld)
        .update();
  }

  public void beganAt(String id, String time) {
    database
        .sql("UPDATE regulation.saved_run SET begun_at = ?::timestamptz WHERE id = ?")
        .param(time)
        .param(id)
        .update();
  }

  public void free(String id) {
    database
        .sql("UPDATE regulation.saved_run SET held_by = NULL, held_until = NULL WHERE id = ?")
        .param(id)
        .update();
  }

  public List<String> jobsThatTookTheLock() {
    return database.sql("SELECT name FROM regulation.shedlock").query(String.class).list();
  }

  public int releasedRuns() {
    return database
        .sql("SELECT count(*) FROM regulation.lg4jthreadtag")
        .query(Integer.class)
        .single();
  }

  public void awaitOnly(String... ids) {
    await()
        .atMost(PATIENCE)
        .untilAsserted(() ->
            assertThat(
                    database
                        .sql("SELECT id FROM regulation.saved_run ORDER BY id")
                        .query(String.class)
                        .list())
                .containsExactly(ids));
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
