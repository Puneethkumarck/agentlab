package com.agentlab.newsdesk;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class PostgresDownBusinessTest extends BusinessTest {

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
  void reconnect() {
    SharedPostgres.reconnect(inUse);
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
}
