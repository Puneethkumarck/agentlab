package com.agentlab.regulation;

import java.util.List;

import org.springframework.boot.test.web.server.LocalServerPort;

class GraphRunTelemetryBusinessTest extends RunTelemetryBusinessTest {

  GraphRunTelemetryBusinessTest(@LocalServerPort int port) {
    super(port, List.of("spring_ai chat_client", "tool _calling "));
  }
}
