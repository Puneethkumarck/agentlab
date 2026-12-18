package com.agentlab.research.infrastructure.config;

import static com.agentlab.research.test.fixtures.ResearchPropertiesFixtures.loopBinder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.infrastructure.engine.FrameworkLoopResearchAdapter;
import com.agentlab.research.infrastructure.engine.HandWrittenLoopResearchAdapter;
import com.agentlab.research.test.fixtures.ResearchPropertiesFixtures;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.context.properties.bind.BindException;

@ExtendWith(MockitoExtension.class)
class ResearchEngineConfigurationTest {

  @Mock private FrameworkLoopResearchAdapter framework;
  @Mock private HandWrittenLoopResearchAdapter handWritten;

  @Test
  void shouldPickFrameworkLoop() {
    // given
    var properties = ResearchPropertiesFixtures.withLoop(ResearchProperties.Loop.FRAMEWORK);

    // when
    var engine =
        new ResearchEngineConfiguration().researchEngine(properties, framework, handWritten);

    // then
    assertThat(engine).isSameAs(framework);
  }

  @Test
  void shouldPickHandWrittenLoop() {
    // given
    var properties = ResearchPropertiesFixtures.withLoop(ResearchProperties.Loop.HAND_WRITTEN);

    // when
    var engine =
        new ResearchEngineConfiguration().researchEngine(properties, framework, handWritten);

    // then
    assertThat(engine).isSameAs(handWritten);
  }

  @Test
  void shouldBindHandWrittenFromItsConfigValue() {
    // given
    var binder = loopBinder("hand-written");

    // when
    var loop = binder.bind("research.loop", ResearchProperties.Loop.class).get();

    // then
    assertThat(loop).isEqualTo(ResearchProperties.Loop.HAND_WRITTEN);
  }

  @Test
  void shouldFailToBindUnknownLoop() {
    // given
    var binder = loopBinder("react");

    // when/then
    assertThatThrownBy(() -> binder.bind("research.loop", ResearchProperties.Loop.class))
        .isInstanceOf(BindException.class);
  }
}
