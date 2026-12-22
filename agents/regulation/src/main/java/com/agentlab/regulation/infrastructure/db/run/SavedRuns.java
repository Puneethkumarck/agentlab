package com.agentlab.regulation.infrastructure.db.run;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import lombok.RequiredArgsConstructor;

import java.util.Optional;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SavedRuns {

  private static final Table<Record> RUNS = table(name("regulation", "saved_run"));
  private static final Field<String> ID = field(name("id"), String.class);
  private static final Field<String> QUESTION_HASH = field(name("question_hash"), String.class);
  private static final Field<String> VERSIONS = field(name("versions"), String.class);

  private final DSLContext database;

  public Optional<SavedRun> find(String id) {
    return database
        .select(ID, QUESTION_HASH, VERSIONS)
        .from(RUNS)
        .where(ID.eq(id))
        .fetchOptional(row -> new SavedRun(row.get(ID), row.get(QUESTION_HASH), row.get(VERSIONS)));
  }

  public void begin(SavedRun run) {
    database.transaction(configuration -> {
      var transaction = configuration.dsl();
      transaction.deleteFrom(RUNS).where(ID.eq(run.id())).execute();
      transaction
          .insertInto(RUNS)
          .set(ID, run.id())
          .set(QUESTION_HASH, run.questionHash())
          .set(VERSIONS, run.versions())
          .execute();
    });
  }
}
