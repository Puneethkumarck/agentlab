package com.agentlab.regulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.config.SavedRunRows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class DeleteOldRunsBusinessTest extends BusinessTest {

  private static final String ALL_THE_TIME =
      "--application.schedule.deleteOldRuns.fixed-delay=PT0.05S";

  private final List<OtherVariant> agents = new ArrayList<>();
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

  @AfterEach
  void stopTheAgents() {
    agents.forEach(OtherVariant::close);
  }

  @ParameterizedTest
  @ValueSource(strings = {"langgraph", "graph"})
  void shouldDeleteOldRunsAtTheStart(String variant) {
    // given
    rows.add("old", 31);
    rows.add("young", 29);

    // when
    agents.add(OtherVariant.startOn(database, variant));

    // then
    rows.awaitOnly("young");
    assertThat(rows.jobsThatTookTheLock()).containsExactly("deleteOldRunsTask");
  }

  @Test
  void shouldKeepRunsAsLongAsTheSettingSays() {
    // given
    rows.add("one-day", 1);
    rows.add("three-days", 3);

    // when
    agents.add(OtherVariant.startOn(database, "langgraph", "--regulation.saved-runs.keep-days=2"));

    // then
    rows.awaitOnly("one-day");
  }

  @Test
  void shouldDeleteARunThatWasStillGoingOnceItHasFreedItsId() {
    // given
    rows.add("going", 31);
    rows.leaveHeld("going", 3_600);
    rows.add("old", 31);
    agents.add(OtherVariant.startOn(database, "langgraph", ALL_THE_TIME));
    rows.awaitOnly("going");

    // when
    rows.free("going");

    // then
    rows.awaitOnly();
  }

  @Test
  void shouldLetTwoInstancesCleanUpAtOnce() {
    // given
    agents.add(OtherVariant.startOn(database, "langgraph", ALL_THE_TIME));
    agents.add(OtherVariant.startOn(database, "langgraph", ALL_THE_TIME));
    rows.add("young", 29);

    // when
    rows.add("old", 31);

    // then
    rows.awaitOnly("young");
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "3651", "a month"})
  void shouldNotStartWithANumberOfDaysThatMakesNoSense(String days) {
    // when
    var thrown =
        catchThrowable(() ->
            OtherVariant.startOn(
                database, "langgraph", "--regulation.saved-runs.keep-days=" + days));

    // then
    assertThat(thrown).hasStackTraceContaining("regulation.saved-runs.keep-days");
  }
}
