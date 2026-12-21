package com.agentlab.platform.checkpoint;

import static com.agentlab.platform.checkpoint.CheckpointFixtures.claimBy;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;

import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class AgentCheckpointAutoConfigurationIntegrationTest {

  private static final String ENABLED = "agentlab.checkpoints.enabled=true";

  private final ApplicationContextRunner context =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(AgentCheckpointAutoConfiguration.class));

  @Test
  void shouldStartWithoutADatabaseOrItsLibraries() {
    // given
    var withoutLibraries =
        context.withClassLoader(new FilteredClassLoader(DSLContext.class, Flyway.class));

    // when
    withoutLibraries.run(started -> {
      // then
      assertThat(started).hasNotFailed().doesNotHaveBean(CheckpointStore.class);
    });
  }

  @Test
  void shouldKeepNoCheckpointsForAnAgentThatDoesNotAskForThem() {
    // given
    var withDatabase = context.withUserConfiguration(CheckpointDatabaseConfiguration.class);

    // when
    withDatabase.run(started -> {
      // then
      assertThat(started).hasNotFailed().doesNotHaveBean(CheckpointStore.class);
    });
  }

  @Test
  void shouldCreateItsTablesWithoutAFlywayBeanThatWouldStopTheAgentsOwn() {
    // given
    var asked =
        context
            .withUserConfiguration(CheckpointDatabaseConfiguration.class)
            .withPropertyValues(ENABLED);

    // when
    asked.run(started -> {
      // then
      assertThat(started).hasNotFailed().doesNotHaveBean(Flyway.class);
      var hold = started.getBean(CheckpointStore.class).claim(claimBy(RunId.random()));
      assertThat(hold.earlierRun()).isEmpty();
    });
  }
}
