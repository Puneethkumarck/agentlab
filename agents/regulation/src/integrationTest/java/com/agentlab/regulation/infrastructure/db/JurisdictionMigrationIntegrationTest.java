package com.agentlab.regulation.infrastructure.db;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.infrastructure.db.run.OutcomeJson;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class JurisdictionMigrationIntegrationTest {

  private static final String ANSWERED_BEFORE =
      """
      {"kind": "answered", "runId": {"value": "0199f0a4-0000-7000-8000-000000000382"}, "claims": [], "acts": [
        {"key": "genius", "shortName": "GENIUS Act", "title": "Public Law", "identifier": "119-27",
         "version": "2025-07-18", "origin": "https://example.org/genius", "licence": "None",
         "format": "US_PUBLIC_LAW"},
        {"key": "mica", "shortName": "MiCA", "title": "Regulation", "identifier": "2023/1114",
         "version": "2024-01-09", "origin": "https://example.org/mica", "licence": "CC BY 4.0",
         "format": "CONSOLIDATED_EU_ACT"}]}
      """;

  private TestDatabase database;
  private JdbcClient sql;

  @BeforeEach
  void migrateToTheVersionBefore() {
    database = SharedPostgres.newDatabase();
    sql =
        JdbcClient.create(
            new DriverManagerDataSource(database.url(), database.username(), database.password()));
    migrateTo("9");
  }

  @Test
  void shouldGiveTheActsOfAnAnswerSavedBeforeTheirJurisdictionAndNotice() {
    // given
    save("before", ANSWERED_BEFORE);

    // when
    migrateTo("latest");

    // then
    assertThat(((AnswerRun.Answered) OutcomeJson.read(outcomeOf("before"))).acts())
        .satisfiesExactly(
            genius -> {
              assertThat(genius.jurisdiction()).isEqualTo("United States");
              assertThat(genius.notice()).contains("as enacted, without later amendments");
              assertThat(genius.missingAmendments()).isEmpty();
            },
            mica -> {
              assertThat(mica.jurisdiction()).isEqualTo("European Union");
              assertThat(mica.notice()).contains("no legal effect", "authentic");
              assertThat(mica.missingAmendments()).isEmpty();
            });
  }

  @Test
  void shouldLeaveEveryOtherOutcomeAsItIs() {
    // given
    var stopped = "{\"kind\":\"stopped\",\"outcome\":\"TIMEOUT\"}";
    var withNul = "{\"kind\":\"answered\",\"claims\":[{\"text\":\"\\u0000\"}],\"acts\":[]}";
    save("stopped", stopped);
    save("unreadable", "{half");
    save("nul", withNul);

    // when
    migrateTo("latest");

    // then
    assertThat(outcomeOf("stopped")).isEqualTo(stopped);
    assertThat(outcomeOf("unreadable")).isEqualTo("{half");
    assertThat(outcomeOf("nul")).isEqualTo(withNul);
  }

  @Test
  void shouldNameTheJurisdictionOfAnActStoredBefore() {
    // given
    sql.sql(
            "INSERT INTO regulation.act (key, position, short_name, title, identifier, version, origin, licence, format)"
                + " VALUES ('genius', 0, 'G', 'G', 'G', '2025-07-18', 'https://example.org', 'None', 'US_PUBLIC_LAW')")
        .update();

    // when
    migrateTo("latest");

    // then
    assertThat(sql.sql("SELECT jurisdiction FROM regulation.act").query(String.class).single())
        .isEqualTo("United States");
  }

  private void migrateTo(String version) {
    Flyway.configure()
        .dataSource(database.url(), database.username(), database.password())
        .locations("classpath:db/regulation")
        .defaultSchema("regulation")
        .table("regulation_schema_history")
        .target(version)
        .load()
        .migrate();
  }

  private void save(String id, String outcome) {
    sql.sql(
            "INSERT INTO regulation.saved_run (id, question_hash, versions, outcome) VALUES (?, 'h', 'v', ?)")
        .params(id, outcome)
        .update();
  }

  private String outcomeOf(String id) {
    return sql.sql("SELECT outcome FROM regulation.saved_run WHERE id = ?")
        .param(id)
        .query(String.class)
        .single();
  }
}
