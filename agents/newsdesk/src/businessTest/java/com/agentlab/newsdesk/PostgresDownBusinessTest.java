package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.config.StartedNewsdesk.CHANNEL;
import static com.agentlab.platform.slack.test.SlackAction.told;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;

import com.zaxxer.hikari.HikariDataSource;

import java.sql.SQLException;
import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

class PostgresDownBusinessTest extends SlackBusinessTest {

  @Autowired private DataSource pool;

  private TestDatabase inUse;

  PostgresDownBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void findTheDatabaseInUse() {
    var name = database.fetchSingle("SELECT current_database() AS name").get("name", String.class);
    inUse = new TestDatabase("", 0, name, "", "");
  }

  @AfterEach
  void reconnectWithoutTheBrokenConnections() throws SQLException {
    SharedPostgres.reconnect(inUse);
    pool.unwrap(HikariDataSource.class).getHikariPoolMXBean().softEvictConnections();
  }

  @Test
  void shouldAnswerAnInternalErrorWithoutAModelCall() {
    // given
    SharedPostgres.disconnect(inUse);

    // when
    var reply = send("{\"date\":\"2026-02-10\"}");

    // then
    assertThat(reply.status()).isEqualTo(500);
    assertThat(reply.error().code()).isEqualTo("AGL-NWS-0004");
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldStartNothingForACommandItCannotCount() {
    // given
    SharedPostgres.disconnect(inUse);

    // when
    slack.command(CHANNEL, "2026-02-10");

    // then
    slack.awaitAction(
        told("Something went wrong (AGL-NWS-0004), and no digest was posted. Ask again later."));
    assertThat(anthropic.messageRequests()).isEmpty();
  }
}
