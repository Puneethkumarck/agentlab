package com.agentlab.regulation.application.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.domain.answer.AnswerEngine;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.exceptions.UnknownActException;
import com.agentlab.regulation.domain.search.ProvisionLookup;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestionHandlerTest {

  private static final Question QUESTION = new Question("What is a lamp?", List.of("lamps"));

  private static final SavedRunId ID = new SavedRunId("my-run");

  @Mock private ProvisionLookup lookup;
  @Mock private AnswerEngine engine;
  @InjectMocks private QuestionHandler handler;

  @Test
  void shouldAnswerAQuestionAboutActsThatAreHeld() {
    // given
    var run = new AnswerRun.Stopped(RunId.random(), RunOutcome.TIMEOUT);
    given(engine.answer(QUESTION, ID)).willReturn(run);

    // when
    var ended = handler.ask(QUESTION, ID);

    // then
    assertThat(ended).isEqualTo(run);
    then(lookup).should().refuseUnknownActs(List.of("lamps"));
  }

  @Test
  void shouldNotStartARunForAnUnknownAct() {
    // given
    var unknown = UnknownActException.of(List.of("lamps"), List.of("bells"));
    willThrow(unknown).given(lookup).refuseUnknownActs(List.of("lamps"));

    // when
    var thrown = catchThrowable(() -> handler.ask(QUESTION, ID));

    // then
    assertThat(thrown).isEqualTo(unknown);
    then(engine).shouldHaveNoInteractions();
  }
}
