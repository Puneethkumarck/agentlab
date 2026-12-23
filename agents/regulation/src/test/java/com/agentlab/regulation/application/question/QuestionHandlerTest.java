package com.agentlab.regulation.application.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.domain.answer.AnswerEngine;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.BranchPoint;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.SavedRun;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.answer.SavedRunRepository;
import com.agentlab.regulation.domain.exceptions.LawsNotLoadedException;
import com.agentlab.regulation.domain.exceptions.RunStillGoingException;
import com.agentlab.regulation.domain.exceptions.SavedRunRefusedException;
import com.agentlab.regulation.domain.exceptions.SavedRunTakenException;
import com.agentlab.regulation.domain.exceptions.UnknownActException;
import com.agentlab.regulation.domain.search.ProvisionLookup;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;

@ExtendWith(MockitoExtension.class)
class QuestionHandlerTest {

  private static final Question QUESTION = new Question("What is a lamp?", List.of("lamps"));
  private static final SavedRunId ID = new SavedRunId("my-run");
  private static final AnswerRun RUN = new AnswerRun.Stopped(RunId.random(), RunOutcome.TIMEOUT);

  @Mock private ProvisionLookup lookup;
  @Mock private AnswerEngine engine;
  @Mock private SavedRunRepository savedRuns;
  @Mock private ApplicationAvailability availability;
  @InjectMocks private QuestionHandler handler;

  @Test
  void shouldAnswerAQuestionAboutActsThatAreHeld() {
    // given
    given(engine.answer(QUESTION, null)).willReturn(RUN);

    // when
    var ended = handler.ask(QUESTION, null);

    // then
    assertThat(ended).isEqualTo(RUN);
    then(lookup).should().refuseUnknownActs(List.of("lamps"));
    then(savedRuns).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotStartARunForAnUnknownAct() {
    // given
    var unknown = UnknownActException.of(List.of("lamps"), List.of("bells"));
    willThrow(unknown).given(lookup).refuseUnknownActs(List.of("lamps"));

    // when
    var thrown = catchThrowable(() -> handler.ask(QUESTION, null));

    // then
    assertThat(thrown).isEqualTo(unknown);
    then(engine).shouldHaveNoInteractions();
  }

  @Test
  void shouldRefuseAnIdWhenNoRunIsSaved() {
    // when
    var thrown = catchThrowable(() -> handler.ask(QUESTION, ID));

    // then
    assertThat(thrown)
        .isInstanceOf(SavedRunRefusedException.class)
        .hasMessageContaining("saves no runs");
    then(engine).should(never()).answer(QUESTION, ID);
  }

  @Test
  void shouldRefuseAnyQuestionUntilTheLawsAreStored() {
    // given
    given(availability.getReadinessState()).willReturn(ReadinessState.REFUSING_TRAFFIC);
    given(engine.savesRuns()).willReturn(true);

    // when
    var thrown = catchThrowable(() -> handler.ask(QUESTION, ID));

    // then
    assertThat(thrown).isInstanceOf(LawsNotLoadedException.class);
    then(savedRuns).shouldHaveNoInteractions();
    then(lookup).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotTellAnIdThatCannotBeUsedToTryAgain() {
    // given
    lenient().when(availability.getReadinessState()).thenReturn(ReadinessState.REFUSING_TRAFFIC);

    // when
    var thrown = catchThrowable(() -> handler.ask(QUESTION, ID));

    // then
    assertThat(thrown).isInstanceOf(SavedRunRefusedException.class);
  }

  @Test
  void shouldStartARunUnderANewId() {
    // given
    given(engine.savesRuns()).willReturn(true);
    given(savedRuns.find(ID)).willReturn(Optional.empty());
    given(engine.answer(QUESTION, ID)).willReturn(RUN);

    // when
    var ended = handler.ask(QUESTION, ID);

    // then
    assertThat(ended).isEqualTo(RUN);
  }

  @Test
  void shouldRefuseTheIdOfAnotherQuestion() {
    // given
    var other = new Question("What is a bell?", List.of("lamps"));
    given(engine.savesRuns()).willReturn(true);
    given(savedRuns.find(ID)).willReturn(Optional.of(SavedRun.begun(ID, other, "v1")));

    // when
    var thrown = catchThrowable(() -> handler.ask(QUESTION, ID));

    // then
    assertThat(thrown)
        .isInstanceOf(SavedRunTakenException.class)
        .hasMessageContaining("another question");
  }

  @Test
  void shouldRefuseTheIdOfABranch() {
    // given
    var branch =
        SavedRun.begun(ID, QUESTION, "v1").from(new BranchPoint(new SavedRunId("first"), 2));
    given(engine.savesRuns()).willReturn(true);
    given(savedRuns.find(ID)).willReturn(Optional.of(branch));

    // when
    var thrown = catchThrowable(() -> handler.ask(QUESTION, ID));

    // then
    assertThat(thrown)
        .isInstanceOf(SavedRunTakenException.class)
        .hasMessageContaining("belongs to a branch");
    then(engine).should(never()).goOn(QUESTION, ID);
  }

  @Test
  void shouldRefuseTheIdOfARunThatIsStillGoing() {
    // given
    given(engine.savesRuns()).willReturn(true);
    given(savedRuns.find(ID))
        .willReturn(Optional.of(SavedRun.begun(ID, QUESTION, "v1").stillGoing()));

    // when
    var thrown = catchThrowable(() -> handler.ask(QUESTION, ID));

    // then
    assertThat(thrown).isInstanceOf(RunStillGoingException.class);
    then(engine).should(never()).goOn(QUESTION, ID);
    then(engine).should(never()).answer(QUESTION, ID);
  }

  @Test
  void shouldNameTheOtherQuestionEvenWhileItsRunIsStillGoing() {
    // given
    var other = new Question("What is a bell?", List.of("lamps"));
    given(engine.savesRuns()).willReturn(true);
    given(savedRuns.find(ID)).willReturn(Optional.of(SavedRun.begun(ID, other, "v1").stillGoing()));

    // when
    var thrown = catchThrowable(() -> handler.ask(QUESTION, ID));

    // then
    assertThat(thrown).isInstanceOf(SavedRunTakenException.class);
  }

  @Test
  void shouldGiveTheSavedOutcomeWhateverIsInUseNow() {
    // given
    var ended = SavedRun.begun(ID, QUESTION, "v1").endedWith(RUN);
    given(engine.savesRuns()).willReturn(true);
    given(savedRuns.find(ID)).willReturn(Optional.of(ended));

    // when
    var outcome = handler.ask(QUESTION, ID);

    // then
    assertThat(outcome).isEqualTo(RUN);
    then(lookup).shouldHaveNoInteractions();
    then(engine).should(never()).versions();
  }

  @Test
  void shouldGoOnWithAnUnfinishedRunOfTheSameVersions() {
    // given
    given(engine.savesRuns()).willReturn(true);
    given(engine.versions()).willReturn("v1");
    given(savedRuns.find(ID)).willReturn(Optional.of(SavedRun.begun(ID, QUESTION, "v1")));
    given(engine.goOn(QUESTION, ID)).willReturn(RUN);

    // when
    var ended = handler.ask(QUESTION, ID);

    // then
    assertThat(ended).isEqualTo(RUN);
  }

  @Test
  void shouldStartAnewWhenTheVersionsDiffer() {
    // given
    given(engine.savesRuns()).willReturn(true);
    given(engine.versions()).willReturn("v2");
    given(savedRuns.find(ID)).willReturn(Optional.of(SavedRun.begun(ID, QUESTION, "v1")));
    given(engine.answer(QUESTION, ID)).willReturn(RUN);

    // when
    var ended = handler.ask(QUESTION, ID);

    // then
    assertThat(ended).isEqualTo(RUN);
    then(engine).should(never()).goOn(QUESTION, ID);
  }
}
