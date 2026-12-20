package com.agentlab.repodesk.infrastructure.db;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;

import lombok.NoArgsConstructor;

import java.util.function.Supplier;

import org.jooq.exception.DataAccessException;

@NoArgsConstructor(access = PRIVATE)
public final class Statements {

  public static <T> T typed(Supplier<T> statement) {
    try {
      return statement.get();
    } catch (DataAccessException | org.springframework.dao.DataAccessException failure) {
      throw DatabaseUnavailableException.of(failure);
    }
  }
}
