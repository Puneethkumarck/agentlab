package com.agentlab.research;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.infrastructure.engine.FrameworkLoopResearchAdapter;
import com.agentlab.research.infrastructure.engine.HandWrittenLoopResearchAdapter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

class LoopSelectionBusinessTest extends BusinessTest {

  @Autowired private ResearchEngine engine;

  LoopSelectionBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldServeQuestionsWithTheLoopThisSuiteRunsUnder() {
    // given
    var expected =
        "hand-written".equals(System.getProperty("research.loop"))
            ? HandWrittenLoopResearchAdapter.class
            : FrameworkLoopResearchAdapter.class;

    // when
    var active = engine.getClass();

    // then
    assertThat(active).isEqualTo(expected);
  }
}
