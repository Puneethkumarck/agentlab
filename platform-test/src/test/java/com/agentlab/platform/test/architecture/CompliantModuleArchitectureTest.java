package com.agentlab.platform.test.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;

/** Runs the shared agent test the way an agent module does, on a compliant fixture module. */
class CompliantModuleArchitectureTest extends AgentArchitectureTest {

  @Override
  protected String basePackage() {
    return "com.agentlab.fixtures.architecture.compliant";
  }

  @Override
  protected JavaClasses classes() {
    // The fixtures are test classes, which the production import leaves out.
    return new ClassFileImporter().importPackages(basePackage());
  }
}
