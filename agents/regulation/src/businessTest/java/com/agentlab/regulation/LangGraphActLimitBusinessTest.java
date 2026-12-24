package com.agentlab.regulation;

import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "regulation.variant=langgraph")
class LangGraphActLimitBusinessTest extends ActLimitBusinessTest {

  LangGraphActLimitBusinessTest(@LocalServerPort int port) {
    super(port);
  }
}
