package com.agentlab.regulation;

import com.agentlab.regulation.test.recording.RecordedScenario.Setting;

import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "regulation.variant=search")
class RecordedSearchBusinessTest extends RecordedReplyBusinessTest {

  RecordedSearchBusinessTest(@LocalServerPort int port) {
    super(port, Setting.SEARCH);
  }
}
