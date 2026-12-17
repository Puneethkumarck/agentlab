package com.agentlab.platform.test.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.importer.ClassFileImporter;

import org.junit.jupiter.api.Test;

class ProductionClassesTest {

  @Test
  void shouldLeaveOutTestClasses() {
    var classes =
        new ClassFileImporter()
            .withImportOption(AgentArchitectureTest.PRODUCTION_CLASSES)
            .importPackages("com.agentlab.fixtures.architecture");

    assertThat(classes).isEmpty();
  }

  @Test
  void shouldKeepProductionClasses() {
    var classes =
        new ClassFileImporter()
            .withImportOption(AgentArchitectureTest.PRODUCTION_CLASSES)
            .importPackages("com.agentlab.platform.test.architecture");

    assertThat(classes.contain(AgentArchitectureRules.class)).isTrue();
  }
}
