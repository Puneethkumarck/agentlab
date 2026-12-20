package com.agentlab.repodesk;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.repodesk.test.config.StandIns;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public abstract class AgentIntegrationTest {

  @LocalServerPort protected int port;

  @DynamicPropertySource
  static void ownDatabase(DynamicPropertyRegistry registry) {
    StandIns.registerDatabase(registry, SharedPostgres.newDatabase());
  }
}
