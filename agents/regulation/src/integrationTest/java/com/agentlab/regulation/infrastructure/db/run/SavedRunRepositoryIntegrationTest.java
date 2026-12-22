package com.agentlab.regulation.infrastructure.db.run;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.lantern;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.RegulationIntegrationTest;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.BranchPoint;
import com.agentlab.regulation.domain.answer.Citation;
import com.agentlab.regulation.domain.answer.CitedClaim;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.RunHold;
import com.agentlab.regulation.domain.answer.SavedRun;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.answer.SavedRunRepository;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.exceptions.RunStillGoingException;
import com.agentlab.regulation.domain.exceptions.SavedRunTakenException;
import com.agentlab.regulation.test.config.SavedSteps;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SavedRunRepositoryIntegrationTest extends RegulationIntegrationTest {

  private static final Question QUESTION = new Question("Why?", List.of());
  private static final SavedRunId ID = new SavedRunId("my-run");
  private static final SavedRun RUN = SavedRun.begun(ID, QUESTION, "v1");
  private static final AnswerRun OUTCOME =
      new AnswerRun.Stopped(RunId.random(), RunOutcome.STEP_LIMIT);
  private static final Duration LONG = Duration.ofHours(1);
  private static final RunHold FIRST = new RunHold(ID, UUID.randomUUID(), LONG);
  private static final RunHold SECOND = new RunHold(ID, UUID.randomUUID(), LONG);
  private static final RunHold FIRST_AT_ITS_END = new RunHold(ID, FIRST.holder(), Duration.ZERO);

  @Autowired private SavedRunRepository repository;
  @Autowired private DSLContext database;
  @Autowired private DataSource dataSource;

  private SavedSteps steps;

  @BeforeEach
  void deleteTheRuns() {
    steps = new SavedSteps(dataSource, database);
    database.execute("DELETE FROM regulation.saved_run");
  }

  @Test
  void shouldFindNoRunUnderAnUnknownId() {
    // when
    var found = repository.find(new SavedRunId("unknown"));

    // then
    assertThat(found).isEmpty();
  }

  @Test
  void shouldFindARunThatIsStillGoing() {
    // given
    repository.begin(RUN, FIRST);

    // when
    var found = repository.find(ID);

    // then
    assertThat(found).contains(RUN.stillGoing());
  }

  @Test
  void shouldKeepTheQuestionWithItsActs() {
    // given
    var run = SavedRun.begun(ID, new Question("Why?", List.of("lamps", "bells")), "v1");
    repository.begin(run, FIRST);

    // when
    var found = repository.find(ID);

    // then
    assertThat(found).contains(run.stillGoing());
  }

  @Test
  void shouldKeepWhereABranchCameFrom() {
    // given
    var branch = RUN.from(new BranchPoint(new SavedRunId("original"), 4));
    repository.begin(branch, FIRST);

    // when
    var found = repository.find(ID);

    // then
    assertThat(found).contains(branch.stillGoing());
  }

  @Test
  void shouldFindARunSavedBeforeItsQuestionWasKept() {
    // given
    repository.begin(RUN, FIRST);
    repository.free(FIRST);
    database.execute("UPDATE regulation.saved_run SET question = NULL, acts = NULL");

    // when
    var found = repository.find(ID);

    // then
    assertThat(found).contains(new SavedRun(ID, null, RUN.questionHash(), "v1", null, false, null));
  }

  @Test
  void shouldKeepTheQuestionOfAnEarlierRunThatGoesOn() {
    // given
    repository.begin(RUN, FIRST);
    repository.free(FIRST);
    database.execute("UPDATE regulation.saved_run SET question = NULL, acts = NULL");
    repository.takeOver(RUN, SECOND);

    // when
    var found = repository.find(ID);

    // then
    assertThat(found).contains(RUN.stillGoing());
  }

  @Test
  void shouldKeepAQuestionWithoutTheCharacterThatPostgresCannotHold() {
    // given
    var asked = new Question("Why\u0000?", List.of());
    repository.begin(SavedRun.begun(ID, asked, "v1"), FIRST);

    // when
    var found = repository.find(ID);

    // then
    var hash = SavedRun.begun(ID, asked, "v1").questionHash();
    assertThat(found).contains(new SavedRun(ID, QUESTION, hash, "v1", null, true, null));
  }

  @Test
  void shouldKeepTheOutcomeOfARunAndFreeItsId() {
    // given
    var citation =
        new Citation(ProvisionAddress.parse("lantern:3(1)(a)"), "Art. 3(1)(a)", "test each one;");
    var outcome =
        new AnswerRun.Answered(
            RunId.random(),
            List.of(new CitedClaim("Test it.", List.of(citation))),
            List.of(lantern()));
    repository.begin(RUN, FIRST);
    repository.end(FIRST, outcome);

    // when
    var found = repository.find(ID);

    // then
    assertThat(found).contains(RUN.endedWith(outcome));
  }

  @Test
  void shouldDeleteTheEarlierStepsWhenARunBeginsAnew() throws Exception {
    // given
    var again = SavedRun.begun(ID, QUESTION, "v2");
    repository.begin(RUN, FIRST);
    steps.save(FIRST);
    repository.free(FIRST);

    // when
    repository.begin(again, SECOND);

    // then
    assertThat(repository.find(ID)).contains(again.stillGoing());
    assertThat(steps.count()).isZero();
  }

  @Test
  void shouldLetTheHolderBeginAnew() {
    // given
    repository.begin(RUN, FIRST);

    // when
    repository.begin(RUN, FIRST);

    // then
    assertThat(repository.find(ID)).contains(RUN.stillGoing());
  }

  @Test
  void shouldNotBeginARunWhoseIdIsHeld() throws Exception {
    // given
    repository.begin(RUN, FIRST);
    steps.save(FIRST);

    // when
    var thrown = catchThrowable(() -> repository.begin(RUN, SECOND));

    // then
    assertThat(thrown).isInstanceOf(RunStillGoingException.class);
    assertThat(steps.count()).isOne();
  }

  @Test
  void shouldNotBeginARunThatHasJustEnded() {
    // given
    repository.begin(RUN, FIRST);
    repository.end(FIRST, OUTCOME);

    // when
    var thrown = catchThrowable(() -> repository.begin(RUN, SECOND));

    // then
    assertThat(thrown).isInstanceOf(RunStillGoingException.class);
    assertThat(repository.find(ID)).contains(RUN.endedWith(OUTCOME));
  }

  @Test
  void shouldNotBeginARunUnderAnIdThatAnotherQuestionHasJustTaken() {
    // given
    repository.begin(RUN, FIRST);
    var other = SavedRun.begun(ID, new Question("Why not?", List.of()), "v1");

    // when
    var thrown = catchThrowable(() -> repository.begin(other, SECOND));

    // then
    assertThat(thrown).isInstanceOf(SavedRunTakenException.class);
  }

  @Test
  void shouldKeepTheStoppedRunOfAnotherQuestion() throws Exception {
    // given
    repository.begin(RUN, FIRST);
    steps.save(FIRST);
    repository.free(FIRST);
    var other = SavedRun.begun(ID, new Question("Why not?", List.of()), "v1");

    // when
    var thrown = catchThrowable(() -> repository.begin(other, SECOND));

    // then
    assertThat(thrown).isInstanceOf(SavedRunTakenException.class);
    assertThat(repository.find(ID)).contains(RUN);
    assertThat(steps.count()).isOne();
  }

  @Test
  void shouldNotTakeOverARunThatIsHeld() {
    // given
    repository.begin(RUN, FIRST);

    // when
    var thrown = catchThrowable(() -> repository.takeOver(RUN, SECOND));

    // then
    assertThat(thrown).isInstanceOf(RunStillGoingException.class);
  }

  @Test
  void shouldNotTakeOverARunThatHasBegunAnewWithOtherVersions() {
    // given
    repository.begin(SavedRun.begun(ID, QUESTION, "v2"), FIRST);
    repository.free(FIRST);

    // when
    var thrown = catchThrowable(() -> repository.takeOver(RUN, SECOND));

    // then
    assertThat(thrown).isInstanceOf(RunStillGoingException.class);
  }

  @Test
  void shouldTakeOverARunWhoseLeaseHasRunOut() {
    // given
    repository.begin(RUN, FIRST_AT_ITS_END);

    // when
    repository.takeOver(RUN, SECOND);

    // then
    assertThat(repository.find(ID)).contains(RUN.stillGoing());
  }

  @Test
  void shouldRenewTheLeaseWithEachStep() throws Exception {
    // given
    repository.begin(RUN, FIRST_AT_ITS_END);

    // when
    steps.save(FIRST);

    // then
    assertThat(steps.secondsHeld(ID)).isBetween(3_500, 3_600);
    assertThat(steps.count()).isOne();
  }

  @Test
  void shouldSaveNoStepOfARunThatLostItsId() {
    // given
    repository.begin(RUN, FIRST_AT_ITS_END);
    repository.takeOver(RUN, SECOND);

    // when
    var thrown = catchThrowable(() -> steps.save(FIRST));

    // then
    assertThat(thrown).isInstanceOf(RunStillGoingException.class);
    assertThat(steps.count()).isZero();
  }

  @Test
  void shouldSaveNoOutcomeOfARunThatLostItsId() {
    // given
    repository.begin(RUN, FIRST_AT_ITS_END);
    repository.takeOver(RUN, SECOND);

    // when
    var thrown = catchThrowable(() -> repository.end(FIRST, OUTCOME));

    // then
    assertThat(thrown).isInstanceOf(RunStillGoingException.class);
    assertThat(repository.find(ID)).contains(RUN.stillGoing());
  }

  @Test
  void shouldNotFreeAnIdThatAnotherRunHolds() {
    // given
    repository.begin(RUN, FIRST_AT_ITS_END);
    repository.takeOver(RUN, SECOND);

    // when
    repository.free(FIRST);

    // then
    assertThat(repository.find(ID)).contains(RUN.stillGoing());
  }

  @Test
  void shouldDeleteAnOldRunWithItsSteps() throws Exception {
    // given
    repository.begin(RUN, FIRST);
    steps.save(FIRST);
    repository.end(FIRST, OUTCOME);
    steps.makeOld(ID, 31);

    // when
    var deleted = repository.deleteOlderThan(30);

    // then
    assertThat(deleted).isOne();
    assertThat(repository.find(ID)).isEmpty();
    assertThat(steps.rowsOfTheLibrary()).isZero();
  }

  @Test
  void shouldKeepARunThatIsNotOldEnough() throws Exception {
    // given
    repository.begin(RUN, FIRST);
    steps.save(FIRST);
    repository.free(FIRST);
    steps.makeOld(ID, 29);

    // when
    var deleted = repository.deleteOlderThan(30);

    // then
    assertThat(deleted).isZero();
    assertThat(repository.find(ID)).contains(RUN);
    assertThat(steps.count()).isOne();
  }

  @Test
  void shouldKeepAnOldRunThatIsStillGoing() {
    // given
    repository.begin(RUN, FIRST);
    steps.makeOld(ID, 31);

    // when
    var deleted = repository.deleteOlderThan(30);

    // then
    assertThat(deleted).isZero();
    assertThat(repository.find(ID)).contains(RUN.stillGoing());
  }

  @Test
  void shouldKeepAnOldRunWhoseLeaseHasOnlyJustRunOut() {
    // given
    repository.begin(RUN, FIRST_AT_ITS_END);
    steps.makeOld(ID, 31);

    // when
    var deleted = repository.deleteOlderThan(30);

    // then
    assertThat(deleted).isZero();
  }

  @Test
  void shouldDeleteAnOldRunWhoseLeaseRanOutMoreThanADayAgo() {
    // given
    repository.begin(RUN, new RunHold(ID, FIRST.holder(), Duration.ofHours(-25)));
    steps.makeOld(ID, 31);

    // when
    var deleted = repository.deleteOlderThan(30);

    // then
    assertThat(deleted).isOne();
  }
}
