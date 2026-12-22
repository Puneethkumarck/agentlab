package com.agentlab.regulation.infrastructure.db.run;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.SavedRun;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.answer.SavedRunRepository;

import lombok.RequiredArgsConstructor;

import java.util.Optional;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SavedRunRepositoryAdapter implements SavedRunRepository {

  private static final Table<Record> RUNS = table(name("regulation", "saved_run"));
  private static final Field<String> ID = field(name("id"), String.class);
  private static final Field<String> QUESTION_HASH = field(name("question_hash"), String.class);
  private static final Field<String> VERSIONS = field(name("versions"), String.class);
  private static final Field<String> OUTCOME = field(name("outcome"), String.class);

  private final DSLContext database;

  @Override
  public Optional<SavedRun> find(SavedRunId id) {
    return database
        .select(QUESTION_HASH, VERSIONS, OUTCOME)
        .from(RUNS)
        .where(ID.eq(id.value()))
        .fetchOptional(row ->
            new SavedRun(
                id,
                row.get(QUESTION_HASH),
                row.get(VERSIONS),
                Optional.ofNullable(row.get(OUTCOME)).map(OutcomeJson::read).orElse(null)));
  }

  @Override
  public void begin(SavedRun run) {
    database.transaction(configuration -> {
      var transaction = configuration.dsl();
      transaction.deleteFrom(RUNS).where(ID.eq(run.id().value())).execute();
      transaction
          .insertInto(RUNS)
          .set(ID, run.id().value())
          .set(QUESTION_HASH, run.questionHash())
          .set(VERSIONS, run.versions())
          .execute();
    });
  }

  @Override
  public void end(SavedRunId id, AnswerRun outcome) {
    database
        .update(RUNS)
        .set(OUTCOME, OutcomeJson.write(outcome))
        .where(ID.eq(id.value()))
        .execute();
  }
}
