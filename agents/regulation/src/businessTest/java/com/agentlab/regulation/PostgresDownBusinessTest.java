package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.regulation.test.web.SecurityHeaders.assertClosedToOtherSites;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;

import com.zaxxer.hikari.HikariDataSource;

import java.sql.SQLException;
import javax.sql.DataSource;

import org.jooq.DSLContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;

class PostgresDownBusinessTest extends BusinessTest {

  @Autowired private DataSource pool;
  @Autowired private DSLContext database;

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
  void shouldAnswerAnInternalErrorWithoutItsCause() {
    // given
    SharedPostgres.disconnect(inUse);

    // when
    var response = refused(HttpMethod.GET, "/v1/acts");

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(500);
    assertThat(response.getBody()).isEqualTo(apiError("AGL-REG-0004", "Internal Server Error"));
    assertClosedToOtherSites(response);
  }
}
