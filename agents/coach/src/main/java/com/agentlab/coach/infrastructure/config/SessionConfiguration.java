package com.agentlab.coach.infrastructure.config;

import java.time.Clock;
import javax.sql.DataSource;

import org.springframework.ai.session.jdbc.JdbcSessionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration(proxyBeanMethods = false)
class SessionConfiguration {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  JdbcSessionRepository sessionLog(DataSource database, PlatformTransactionManager transactions) {
    return JdbcSessionRepository.builder()
        .dataSource(database)
        .transactionManager(transactions)
        .build();
  }
}
