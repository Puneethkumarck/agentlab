package com.agentlab.regulation;

import java.util.List;

import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "regulation.variant=langgraph")
class LangGraphRunTelemetryBusinessTest extends RunTelemetryBusinessTest {

  LangGraphRunTelemetryBusinessTest(@LocalServerPort int port) {
    super(port, List.of("spring_ai chat_client", "spring_ai chat_client"));
  }
}
