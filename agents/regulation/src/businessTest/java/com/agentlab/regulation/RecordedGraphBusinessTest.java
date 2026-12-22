package com.agentlab.regulation;

import com.agentlab.regulation.test.recording.RecordedScenario.Setting;

import org.springframework.boot.test.web.server.LocalServerPort;

class RecordedGraphBusinessTest extends RecordedReplyBusinessTest {

  RecordedGraphBusinessTest(@LocalServerPort int port) {
    super(port, Setting.GRAPH);
  }
}
