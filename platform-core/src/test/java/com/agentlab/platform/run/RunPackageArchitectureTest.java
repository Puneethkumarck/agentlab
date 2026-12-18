package com.agentlab.platform.run;

import static com.agentlab.platform.test.architecture.AgentArchitectureRules.RUN_PACKAGE;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.runPackageIsSpringFree;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.agentlab.platform.test.architecture.AgentArchitectureTest;

import com.tngtech.archunit.core.importer.ClassFileImporter;

import org.junit.jupiter.api.Test;

class RunPackageArchitectureTest {

  @Test
  void shouldKeepRunPackageFreeOfSpring() {
    // given
    var classes =
        new ClassFileImporter()
            .withImportOption(AgentArchitectureTest.PRODUCTION_CLASSES)
            .importPackages(RUN_PACKAGE);

    // when/then
    assertThatCode(() -> runPackageIsSpringFree().check(classes)).doesNotThrowAnyException();
  }
}
