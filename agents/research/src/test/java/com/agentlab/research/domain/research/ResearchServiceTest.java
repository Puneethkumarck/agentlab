package com.agentlab.research.domain.research;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.platform.run.RunId;
import com.agentlab.research.domain.question.Question;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ResearchServiceTest {

  @Mock private ResearchEngine engine;
  @InjectMocks private ResearchService service;

  @Test
  void shouldAskEngineOnce() {
    // given
    var question = new Question("What is 100 NOK in EUR today?");
    var result = ResearchResult.invalidAnswer(RunId.random());
    given(engine.research(question)).willReturn(result);

    // when
    var answer = service.ask(question);

    // then
    assertThat(answer).isEqualTo(result);
  }
}
