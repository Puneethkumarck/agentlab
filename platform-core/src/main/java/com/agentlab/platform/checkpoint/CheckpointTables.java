package com.agentlab.platform.checkpoint;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;

public final class CheckpointTables {

  static final String SCHEMA = "agentlab_checkpoints";
  private static final String HISTORY = "checkpoint_schema_history";
  private static final String LOCATION = "classpath:db/platform-checkpoints";

  private CheckpointTables() {}

  static CheckpointTables createdIn(DataSource database) {
    Flyway.configure()
        .dataSource(database)
        .locations(LOCATION)
        .schemas(SCHEMA)
        .defaultSchema(SCHEMA)
        .table(HISTORY)
        .load()
        .migrate();
    return new CheckpointTables();
  }
}
