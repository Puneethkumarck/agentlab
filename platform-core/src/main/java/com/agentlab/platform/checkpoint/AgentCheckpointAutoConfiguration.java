package com.agentlab.platform.checkpoint;

import java.time.Clock;
import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration(afterName = "org.springframework.boot.jooq.autoconfigure.JooqAutoConfiguration")
@ConditionalOnClass({DSLContext.class, Flyway.class})
@ConditionalOnProperty(CheckpointProperties.PREFIX + ".enabled")
@ConditionalOnBean(DSLContext.class)
@EnableConfigurationProperties(CheckpointProperties.class)
public class AgentCheckpointAutoConfiguration {

  @Bean
  CheckpointTables checkpointTables(DataSource database) {
    return CheckpointTables.createdIn(database);
  }

  @Bean
  @ConditionalOnMissingBean
  CheckpointStore checkpointStore(
      CheckpointTables tables, DSLContext database, CheckpointProperties properties) {
    return new PostgresCheckpointStore(database, Clock.systemUTC(), properties.leaseMargin());
  }
}
