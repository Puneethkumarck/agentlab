package com.agentlab.research;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.checkpoint.CheckpointStore;

import java.util.Arrays;
import java.util.stream.Stream;
import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

class NoDatabaseIntegrationTest extends ResearchIntegrationTest {

  @Autowired private ApplicationContext context;

  @Test
  void shouldStartWithoutADatabaseOrCheckpoints() {
    // when
    var needingADatabase =
        Stream.of(DataSource.class, CheckpointStore.class)
            .flatMap(type -> Arrays.stream(context.getBeanNamesForType(type)))
            .toList();

    // then
    assertThat(needingADatabase).isEmpty();
  }
}
