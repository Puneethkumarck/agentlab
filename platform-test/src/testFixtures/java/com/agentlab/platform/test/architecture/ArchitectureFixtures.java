package com.agentlab.platform.test.architecture;

import static lombok.AccessLevel.PRIVATE;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ArchitectureFixtures {

  public static JavaClasses classesOf(String base) {
    return new ClassFileImporter().importPackages(base);
  }
}
