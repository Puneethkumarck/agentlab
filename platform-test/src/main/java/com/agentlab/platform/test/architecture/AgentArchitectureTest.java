package com.agentlab.platform.test.architecture;

import static com.agentlab.platform.test.architecture.AgentArchitectureRules.agentRules;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.testsResideInPackageOfTheirClass;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

public abstract class AgentArchitectureTest {

  private static final Pattern NON_PRODUCTION_CLASSES =
      Pattern.compile(
          ".*/build/classes/[^/]+/(testFixtures|integrationTest|businessTest)/.*|.*-test-fixtures\\.jar.*");

  public static final ImportOption PRODUCTION_CLASSES =
      location ->
          ImportOption.Predefined.DO_NOT_INCLUDE_TESTS.includes(location)
              && !location.matches(NON_PRODUCTION_CLASSES);

  protected abstract String basePackage();

  protected JavaClasses classes() {
    return new ClassFileImporter()
        .withImportOption(PRODUCTION_CLASSES)
        .importPackages(basePackage());
  }

  @TestFactory
  Stream<DynamicTest> shouldFollowEveryAgentRule() {
    var classes = classes();
    return agentRules(basePackage()).stream()
        .map(rule -> dynamicTest(rule.getDescription(), () -> rule.check(classes)));
  }

  protected JavaClasses classesWithTests() {
    return new ClassFileImporter().importPackages(basePackage());
  }

  @Test
  void shouldKeepTestsInPackageOfTheirClass() {
    testsResideInPackageOfTheirClass(basePackage()).check(classesWithTests());
  }
}
