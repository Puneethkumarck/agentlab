package com.agentlab.platform.test.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;

class CompliantModuleArchitectureTest extends AgentArchitectureTest {

  @Override
  protected String basePackage() {
    return "com.agentlab.fixtures.architecture.compliant";
  }

  @Override
  protected JavaClasses classes() {
    return new ClassFileImporter().importPackages(basePackage());
  }
}
