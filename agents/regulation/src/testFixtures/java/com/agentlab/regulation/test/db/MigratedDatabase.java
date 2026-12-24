package com.agentlab.regulation.test.db;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;

import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

public record MigratedDatabase(TestDatabase database, JdbcClient sql) {

  public static MigratedDatabase at(String version) {
    var migrated = of(SharedPostgres.newDatabase());
    migrated.migrateTo(version);
    return migrated;
  }

  public static MigratedDatabase of(TestDatabase database) {
    var source =
        new DriverManagerDataSource(database.url(), database.username(), database.password());
    return new MigratedDatabase(database, JdbcClient.create(source));
  }

  public void takeBackToBeforeJurisdictions() {
    sql.sql(
            """
            ALTER TABLE regulation.provision
              DROP CONSTRAINT searched_by_both, ADD COLUMN embedding public.vector(384)
            """)
        .update();
    sql.sql("UPDATE regulation.provision SET embedding = embeddings[1]").update();
    sql.sql(
            """
            ALTER TABLE regulation.provision DROP COLUMN embeddings, ADD CONSTRAINT searched_by_both
              CHECK ((search_text IS NULL) = (embedding IS NULL))
            """)
        .update();
    sql.sql(
            """
            ALTER TABLE regulation.act
              DROP COLUMN jurisdiction, DROP COLUMN notice, DROP COLUMN missing_amendments
            """)
        .update();
    sql.sql(
            """
            UPDATE regulation.saved_run SET outcome = (CAST(outcome AS jsonb)
              #- '{acts,0,jurisdiction}' #- '{acts,0,notice}' #- '{acts,0,missingAmendments}')::text
            """)
        .update();
    sql.sql("UPDATE regulation.corpus SET hash = 'before'").update();
    sql.sql("DELETE FROM regulation.regulation_schema_history WHERE version IN ('10', '11')")
        .update();
  }

  public void migrateTo(String version) {
    Flyway.configure()
        .dataSource(database.url(), database.username(), database.password())
        .locations("classpath:db/regulation")
        .defaultSchema("regulation")
        .table("regulation_schema_history")
        .target(version)
        .load()
        .migrate();
  }

  public void saveOutcome(String id, String outcome) {
    sql.sql(
            """
            INSERT INTO regulation.saved_run (id, question_hash, versions, outcome)
            VALUES (?, 'hash', 'v1', ?)
            """)
        .params(id, outcome)
        .update();
  }

  public String outcomeOf(String id) {
    return sql.sql("SELECT outcome FROM regulation.saved_run WHERE id = ?")
        .param(id)
        .query(String.class)
        .single();
  }

  public void storeAUsAct(String key) {
    sql.sql(
            """
            INSERT INTO regulation.act
              (key, position, short_name, title, identifier, version, origin, licence, format)
            VALUES (?, 0, 'An act', 'An act', 'TEST', '2025-07-18', 'https://example.org', 'None',
              'US_PUBLIC_LAW')
            """)
        .param(key)
        .update();
  }

  public String jurisdictionOf(String key) {
    return sql.sql("SELECT jurisdiction FROM regulation.act WHERE key = ?")
        .param(key)
        .query(String.class)
        .single();
  }
}
