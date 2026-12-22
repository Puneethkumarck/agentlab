package com.agentlab.regulation.infrastructure.db.run;

import static lombok.AccessLevel.PRIVATE;
import static org.jooq.impl.DSL.currentOffsetDateTime;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.regulation.domain.answer.RunHold;

import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.jooq.Condition;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.jooq.types.DayToSecond;

@NoArgsConstructor(access = PRIVATE)
final class SavedRunTable {

  static final Table<Record> RUNS = table(name("regulation", "saved_run"));
  static final Field<String> ID = field(name("id"), String.class);
  static final Field<String> QUESTION = field(name("question"), String.class);
  static final Field<String[]> ACTS = field(name("acts"), String[].class);
  static final Field<String> QUESTION_HASH = field(name("question_hash"), String.class);
  static final Field<String> VERSIONS = field(name("versions"), String.class);
  static final Field<String> OUTCOME = field(name("outcome"), String.class);
  static final Field<String> BRANCHED_FROM = field(name("branched_from"), String.class);
  static final Field<Integer> BRANCHED_AT = field(name("branched_at"), Integer.class);
  static final Field<OffsetDateTime> BEGUN_AT = field(name("begun_at"), OffsetDateTime.class);
  static final Field<UUID> HELD_BY = field(name("held_by"), UUID.class);
  static final Field<OffsetDateTime> HELD_UNTIL = field(name("held_until"), OffsetDateTime.class);

  static Condition isHeldBy(RunHold hold) {
    return ID.eq(hold.id().value()).and(HELD_BY.eq(hold.holder()));
  }

  static Condition isOpenTo(RunHold hold) {
    return ID.eq(hold.id().value())
        .and(OUTCOME.isNull())
        .and(isFreeFor(Duration.ZERO).or(HELD_BY.eq(hold.holder())));
  }

  static Condition isFreeFor(Duration time) {
    return HELD_UNTIL.isNull().or(HELD_UNTIL.le(before(time)));
  }

  static Field<OffsetDateTime> before(Duration time) {
    return currentOffsetDateTime().sub(DayToSecond.valueOf(time));
  }

  static Field<OffsetDateTime> endOf(Duration lease) {
    return currentOffsetDateTime().add(DayToSecond.valueOf(lease));
  }
}
