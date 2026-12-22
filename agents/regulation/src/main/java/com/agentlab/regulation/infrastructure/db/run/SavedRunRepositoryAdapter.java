package com.agentlab.regulation.infrastructure.db.run;

import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.ACTS;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.BEGUN_AT;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.BRANCHED_AT;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.BRANCHED_FROM;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.HELD_BY;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.HELD_UNTIL;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.ID;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.OUTCOME;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.QUESTION;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.QUESTION_HASH;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.RUNS;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.VERSIONS;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.before;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.endOf;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.isFreeFor;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.isHeldBy;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.isOpenTo;
import static org.jooq.impl.DSL.currentOffsetDateTime;
import static org.jooq.impl.DSL.field;

import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.BranchPoint;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.RunHold;
import com.agentlab.regulation.domain.answer.SavedRun;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.answer.SavedRunRepository;
import com.agentlab.regulation.domain.exceptions.RunStillGoingException;
import com.agentlab.regulation.domain.exceptions.SavedRunTakenException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.exception.DataAccessException;
import org.jspecify.annotations.Nullable;
import org.springframework.core.NestedRuntimeException;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SavedRunRepositoryAdapter implements SavedRunRepository {

  private static final Field<Boolean> IS_GOING = field(HELD_UNTIL.gt(currentOffsetDateTime()));

  private static final String NOT_STORABLE = "\0";
  private static final Duration GRACE_AFTER_A_LEASE = Duration.ofDays(1);

  private final DSLContext database;

  @Override
  public Optional<SavedRun> find(SavedRunId id) {
    return database
        .select(
            QUESTION, ACTS, QUESTION_HASH, VERSIONS, OUTCOME, IS_GOING, BRANCHED_FROM, BRANCHED_AT)
        .from(RUNS)
        .where(ID.eq(id.value()))
        .fetchOptional(row ->
            new SavedRun(
                id,
                questionOf(row.get(QUESTION), row.get(ACTS)),
                row.get(QUESTION_HASH),
                row.get(VERSIONS),
                Optional.ofNullable(row.get(OUTCOME)).map(OutcomeJson::read).orElse(null),
                Boolean.TRUE.equals(row.get(IS_GOING)),
                originOf(row.get(BRANCHED_FROM), row.get(BRANCHED_AT))));
  }

  @Override
  public void begin(SavedRun run, RunHold hold) {
    var asked = questionOf(run);
    var origin = Optional.ofNullable(run.origin());
    var begun =
        database.transactionResult(configuration -> {
          var transaction = configuration.dsl();
          transaction
              .deleteFrom(RUNS)
              .where(isOpenTo(hold))
              .and(QUESTION_HASH.eq(run.questionHash()))
              .execute();
          return transaction
              .insertInto(RUNS)
              .set(ID, run.id().value())
              .set(QUESTION, storable(asked))
              .set(ACTS, asked.acts().toArray(String[]::new))
              .set(QUESTION_HASH, run.questionHash())
              .set(VERSIONS, run.versions())
              .set(BRANCHED_FROM, origin.map(point -> point.run().value()).orElse(null))
              .set(BRANCHED_AT, origin.map(BranchPoint::step).orElse(null))
              .set(HELD_BY, hold.holder())
              .set(HELD_UNTIL, endOf(hold.lease()))
              .onConflictDoNothing()
              .execute();
        });
    if (begun == 0) {
      throw refusalOf(run);
    }
  }

  @Override
  public void takeOver(SavedRun run, RunHold hold) {
    var asked = questionOf(run);
    var taken =
        database
            .update(RUNS)
            .set(QUESTION, storable(asked))
            .set(ACTS, asked.acts().toArray(String[]::new))
            .set(HELD_BY, hold.holder())
            .set(HELD_UNTIL, endOf(hold.lease()))
            .where(isOpenTo(hold))
            .and(QUESTION_HASH.eq(run.questionHash()))
            .and(VERSIONS.eq(run.versions()))
            .execute();
    if (taken == 0) {
      throw refusalOf(run);
    }
  }

  @Override
  public void end(RunHold hold, AnswerRun outcome) {
    var ended =
        database
            .update(RUNS)
            .set(OUTCOME, OutcomeJson.write(outcome))
            .setNull(HELD_BY)
            .setNull(HELD_UNTIL)
            .where(isHeldBy(hold))
            .execute();
    if (ended == 0) {
      throw RunStillGoingException.of();
    }
  }

  @Override
  public void free(RunHold hold) {
    try {
      database.update(RUNS).setNull(HELD_BY).setNull(HELD_UNTIL).where(isHeldBy(hold)).execute();
    } catch (DataAccessException | NestedRuntimeException failure) {
      log.warn(
          "The saved run {} could not free its ID, held for {}",
          hold.id().value(),
          hold.lease(),
          failure);
    }
  }

  @Override
  public int deleteOlderThan(int days) {
    return database
        .deleteFrom(RUNS)
        .where(BEGUN_AT.lt(before(Duration.ofDays(days))))
        .and(isFreeFor(GRACE_AFTER_A_LEASE))
        .execute();
  }

  private static @Nullable BranchPoint originOf(@Nullable String run, @Nullable Integer step) {
    return run == null || step == null ? null : new BranchPoint(new SavedRunId(run), step);
  }

  private static Question questionOf(SavedRun run) {
    return Objects.requireNonNull(run.question(), "a run begins and goes on with its question");
  }

  private static String storable(Question question) {
    return question.text().replace(NOT_STORABLE, "");
  }

  private static @Nullable Question questionOf(@Nullable String text, String @Nullable [] acts) {
    return text == null || acts == null ? null : new Question(text, List.of(acts));
  }

  private RuntimeException refusalOf(SavedRun run) {
    return find(run.id())
        .filter(other -> !other.questionHash().equals(run.questionHash()))
        .<RuntimeException>map(other -> SavedRunTakenException.of())
        .orElseGet(RunStillGoingException::of);
  }
}
