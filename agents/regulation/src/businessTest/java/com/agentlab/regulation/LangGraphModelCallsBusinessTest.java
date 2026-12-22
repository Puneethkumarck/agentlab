package com.agentlab.regulation;

import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "regulation.variant=langgraph")
class LangGraphModelCallsBusinessTest extends ModelCallsBusinessTest {

  LangGraphModelCallsBusinessTest(@LocalServerPort int port) {
    super(port);
  }
}
