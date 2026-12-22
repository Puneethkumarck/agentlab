package com.agentlab.regulation;

import com.agentlab.regulation.test.config.TestProperties;
import com.agentlab.regulation.test.recording.RecordedScenario.Setting;

import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = TestProperties.POISONED_ACT)
class RecordedPoisonBusinessTest extends RecordedReplyBusinessTest {

  RecordedPoisonBusinessTest(@LocalServerPort int port) {
    super(port, Setting.POISONED_ACT);
  }
}
