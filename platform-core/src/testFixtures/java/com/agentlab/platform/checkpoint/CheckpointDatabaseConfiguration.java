package com.agentlab.platform.checkpoint;

import com.agentlab.platform.test.postgres.SharedPostgres;

import javax.sql.DataSource;

import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

@Configuration
public class CheckpointDatabaseConfiguration {

  @Bean
  DataSource dataSource() {
    var database = SharedPostgres.newDatabase();
    return new DriverManagerDataSource(database.url(), database.username(), database.password());
  }

  @Bean
  DSLContext dslContext(DataSource source) {
    return DSL.using(source, SQLDialect.POSTGRES);
  }
}
