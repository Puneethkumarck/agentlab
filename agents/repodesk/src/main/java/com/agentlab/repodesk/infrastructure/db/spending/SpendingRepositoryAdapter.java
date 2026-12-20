package com.agentlab.repodesk.infrastructure.db.spending;

import static com.agentlab.repodesk.infrastructure.db.Statements.typed;
import static org.jooq.impl.DSL.excluded;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.repodesk.domain.spending.SpendingRepository;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SpendingRepositoryAdapter implements SpendingRepository {

  private static final Table<Record> SPENDING = table(name("repodesk", "spending"));
  private static final Field<LocalDate> DAY = field(name("day"), LocalDate.class);
  private static final Field<BigDecimal> USD = field(name("usd"), BigDecimal.class);
  private static final Field<BigDecimal> SAVED = field(name("spending", "usd"), BigDecimal.class);

  private final DSLContext database;

  @Override
  public BigDecimal add(LocalDate day, BigDecimal usd) {
    return typed(() ->
        Objects.requireNonNull(
            database
                .insertInto(SPENDING)
                .set(DAY, day)
                .set(USD, usd)
                .onConflict(DAY)
                .doUpdate()
                .set(USD, SAVED.plus(excluded(USD)))
                .returning(USD)
                .fetchOne(USD)));
  }

  @Override
  public BigDecimal spentOn(LocalDate day) {
    return typed(() ->
        database
            .select(USD)
            .from(SPENDING)
            .where(DAY.eq(day))
            .fetchOptional(USD)
            .orElse(BigDecimal.ZERO));
  }
}
