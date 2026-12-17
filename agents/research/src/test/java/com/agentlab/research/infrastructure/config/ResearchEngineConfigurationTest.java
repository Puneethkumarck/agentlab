package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.infrastructure.engine.FrameworkLoopResearchAdapter;
import com.agentlab.research.infrastructure.engine.HandWrittenLoopResearchAdapter;

import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ResearchEngineConfigurationTest {

  @Mock private FrameworkLoopResearchAdapter framework;
  @Mock private HandWrittenLoopResearchAdapter handWritten;

  @ParameterizedTest
  @EnumSource(ResearchProperties.Loop.class)
  void shouldPickTheEngineOfTheConfiguredLoop(ResearchProperties.Loop loop) {
    // given
    var properties = new ResearchProperties(null, null, null, null, loop);
    var expected = loop == ResearchProperties.Loop.FRAMEWORK ? framework : handWritten;

    // when
    var engine =
        new ResearchEngineConfiguration().researchEngine(properties, framework, handWritten);

    // then
    assertThat(engine).isSameAs(expected);
  }
}
