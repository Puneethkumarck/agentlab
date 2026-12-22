package com.agentlab.regulation.application.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.domain.answer.AnswerEngine;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Branch;
import com.agentlab.regulation.domain.answer.BranchPoint;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.SavedRun;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.answer.SavedRunRepository;
import com.agentlab.regulation.domain.exceptions.SavedRunRefusedException;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BranchHandlerTest {

  private static final Question QUESTION = new Question("What is a lamp?", List.of("lamps"));
  private static final SavedRunId ID = new SavedRunId("first");
  private static final Branch BRANCH = new Branch(new BranchPoint(ID, 2), null);
  private static final SavedRun ORIGINAL = SavedRun.begun(ID, QUESTION, "v1");

  @Mock private AnswerEngine engine;
  @Mock private SavedRunRepository savedRuns;
  @InjectMocks private BranchHandler handler;

  static Stream<Arguments> refused() {
    var withoutQuestion = new SavedRun(ID, null, ORIGINAL.questionHash(), "v1", null, false, null);
    return Stream.of(
        Arguments.of(Optional.empty(), "Run first is not saved"),
        Arguments.of(
            Optional.of(ORIGINAL.stillGoing()),
            "Run first is still going; branch once it has ended"),
        Arguments.of(Optional.of(withoutQuestion), "Run first was saved without its question"));
  }

  @Test
  void shouldBranchWithTheQuestionOfTheOriginal() {
    // given
    var ended = new AnswerRun.Stopped(RunId.random(), RunOutcome.TIMEOUT);
    given(engine.savesRuns()).willReturn(true);
    given(engine.versions()).willReturn("v1");
    given(savedRuns.find(ID)).willReturn(Optional.of(ORIGINAL));
    given(engine.branch(QUESTION, BRANCH)).willReturn(ended);

    // when
    var run = handler.branch(BRANCH);

    // then
    assertThat(run).isEqualTo(ended);
  }

  @ParameterizedTest
  @MethodSource("refused")
  void shouldRefuseAnOriginalItCannotGoOnFrom(Optional<SavedRun> original, String message) {
    // given
    given(engine.savesRuns()).willReturn(true);
    given(savedRuns.find(ID)).willReturn(original);

    // when
    var thrown = catchThrowable(() -> handler.branch(BRANCH));

    // then
    assertThat(thrown).hasMessage(message);
    then(engine).should(never()).branch(QUESTION, BRANCH);
  }

  @Test
  void shouldRefuseAnOriginalOfOtherVersions() {
    // given
    given(engine.savesRuns()).willReturn(true);
    given(engine.versions()).willReturn("v2");
    given(savedRuns.find(ID)).willReturn(Optional.of(ORIGINAL));

    // when
    var thrown = catchThrowable(() -> handler.branch(BRANCH));

    // then
    assertThat(thrown).hasMessageStartingWith("Run first was saved with other models");
    then(engine).should(never()).branch(QUESTION, BRANCH);
  }

  @Test
  void shouldRefuseWhenTheVariantSavesNoRuns() {
    // when
    var thrown = catchThrowable(() -> handler.branch(BRANCH));

    // then
    assertThat(thrown).isInstanceOf(SavedRunRefusedException.class);
    then(savedRuns).shouldHaveNoInteractions();
  }
}
