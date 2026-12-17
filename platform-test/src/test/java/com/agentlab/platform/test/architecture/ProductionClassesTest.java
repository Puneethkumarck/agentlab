package com.agentlab.platform.test.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.importer.ClassFileImporter;

import org.junit.jupiter.api.Test;

class ProductionClassesTest {

  private final ClassFileImporter importer =
      new ClassFileImporter().withImportOption(AgentArchitectureTest.PRODUCTION_CLASSES);

  @Test
  void shouldLeaveOutTestClasses() {
    // when
    var classes = importer.importPackages("com.agentlab.fixtures.architecture");

    // then
    assertThat(classes).isEmpty();
  }

  @Test
  void shouldKeepProductionClasses() {
    // when
    var classes = importer.importPackages("com.agentlab.platform.test.architecture");

    // then
    assertThat(classes.contain(AgentArchitectureRules.class)).isTrue();
  }
}
