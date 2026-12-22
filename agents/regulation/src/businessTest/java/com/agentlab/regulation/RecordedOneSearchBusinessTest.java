package com.agentlab.regulation;

import com.agentlab.regulation.test.recording.RecordedScenario.Setting;

import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "regulation.variant=one-search")
class RecordedOneSearchBusinessTest extends RecordedReplyBusinessTest {

  RecordedOneSearchBusinessTest(@LocalServerPort int port) {
    super(port, Setting.ONE_SEARCH);
  }
}
