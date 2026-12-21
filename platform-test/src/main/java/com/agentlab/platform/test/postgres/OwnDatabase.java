package com.agentlab.platform.test.postgres;

import java.util.stream.Stream;

public record OwnDatabase(TestDatabase database, Runnable stop) implements AutoCloseable {

  public String[] arguments(String... more) {
    return Stream.concat(database.arguments(), Stream.of(more)).toArray(String[]::new);
  }

  @Override
  public void close() {
    stop.run();
  }
}
