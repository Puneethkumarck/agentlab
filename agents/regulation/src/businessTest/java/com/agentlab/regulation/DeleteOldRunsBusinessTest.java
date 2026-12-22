package com.agentlab.regulation;

import static java.util.concurrent.CompletableFuture.supplyAsync;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.config.SavedRunRows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class DeleteOldRunsBusinessTest extends BusinessTest {

  private TestDatabase database;
  private SavedRunRows rows;

  DeleteOldRunsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void createTheTables() {
    database = SharedPostgres.newDatabase();
    rows = new SavedRunRows(database);
    OtherVariant.startOn(database, "langgraph").close();
  }

  @ParameterizedTest
  @ValueSource(strings = {"langgraph", "graph"})
  void shouldDeleteOldRunsAtTheStart(String variant) {
    // given
    rows.add("going", 31, 3_600);
    rows.add("old", 31, -1);
    rows.add("young", 29, -1);

    // when
    var agent = OtherVariant.startOn(database, variant);

    // then
    try (agent) {
      rows.awaitOnly("going", "young");
    }
  }

  @Test
  void shouldKeepRunsAsLongAsTheSettingSays() {
    // given
    rows.add("one-day", 1, -1);
    rows.add("three-days", 3, -1);

    // when
    var agent = OtherVariant.startOn(database, "langgraph", "--regulation.saved-runs.keep-days=2");

    // then
    try (agent) {
      rows.awaitOnly("one-day");
    }
  }

  @Test
  void shouldDeleteOldRunsAgainAndAgain() {
    // given
    rows.add("first", 31, -1);
    var agent =
        OtherVariant.startOn(
            database, "langgraph", "--application.schedule.delete-old-runs.fixed-delay=PT0.2S");
    rows.awaitOnly();

    // when
    rows.add("second", 31, -1);

    // then
    try (agent) {
      rows.awaitOnly();
    }
  }

  @Test
  void shouldLetTwoInstancesCleanUpAtOnce() {
    // given
    rows.add("first", 31, -1);
    rows.add("second", 40, -1);
    var first = supplyAsync(() -> OtherVariant.startOn(database, "langgraph"));

    // when
    var second = OtherVariant.startOn(database, "langgraph");

    // then
    try (second;
        var started = first.join()) {
      assertThat(started).isNotNull();
      rows.awaitOnly();
    }
  }
}
