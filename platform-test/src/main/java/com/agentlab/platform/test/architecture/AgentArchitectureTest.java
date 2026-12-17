package com.agentlab.platform.test.architecture;

import static com.agentlab.platform.test.architecture.AgentArchitectureRules.adaptersImplementDomainPorts;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.controllersStayInApplication;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.domainIsFrameworkFree;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.domainUsesOnlyTheRunPackageOfThePlatform;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.domainUsesSpringOnlyForWiringAndTransactions;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.entitiesStayInPersistenceAdapters;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.generalCodingRules;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.layersRespectDependencyDirection;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.noSpringAiOrProviderSdkInDomainOrApplication;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * Every shared agent rule, as unit tests in the fast gate (ADR-0001). An agent module adopts them
 * with one class in {@code src/test/java} that extends this one and names its base package.
 */
public abstract class AgentArchitectureTest {

  private static final Pattern NON_PRODUCTION_CLASSES =
      Pattern.compile(
          ".*/build/classes/[^/]+/(testFixtures|integrationTest)/.*|.*-test-fixtures\\.jar.*");

  /** The module's own production classes: no tests, test fixtures or integration tests. */
  public static final ImportOption PRODUCTION_CLASSES =
      location ->
          ImportOption.Predefined.DO_NOT_INCLUDE_TESTS.includes(location)
              && !location.matches(NON_PRODUCTION_CLASSES);

  /** The module's base package, such as {@code com.agentlab.research}. */
  protected abstract String basePackage();

  /** The classes the rules are checked against: the module's production classes. */
  protected JavaClasses classes() {
    return new ClassFileImporter()
        .withImportOption(PRODUCTION_CLASSES)
        .importPackages(basePackage());
  }

  @Test
  void shouldKeepLayerDependenciesInward() {
    layersRespectDependencyDirection(basePackage()).check(classes());
  }

  @Test
  void shouldKeepDomainFrameworkFree() {
    domainIsFrameworkFree(basePackage()).check(classes());
  }

  @Test
  void shouldUseSpringInDomainOnlyForWiringAndTransactions() {
    domainUsesSpringOnlyForWiringAndTransactions(basePackage()).check(classes());
  }

  @Test
  void shouldKeepSpringAiAndProviderSdksOutOfDomainAndApplication() {
    noSpringAiOrProviderSdkInDomainOrApplication(basePackage()).check(classes());
  }

  @Test
  void shouldUseOnlyRunPackageOfPlatformInDomain() {
    domainUsesOnlyTheRunPackageOfThePlatform(basePackage()).check(classes());
  }

  @Test
  void shouldKeepEntitiesInPersistenceAdapters() {
    entitiesStayInPersistenceAdapters(basePackage()).check(classes());
  }

  @Test
  void shouldKeepControllersInApplication() {
    controllersStayInApplication(basePackage()).check(classes());
  }

  @Test
  void shouldImplementDomainPortInEveryAdapter() {
    adaptersImplementDomainPorts(basePackage()).check(classes());
  }

  @Test
  void shouldFollowGeneralCodingRules() {
    generalCodingRules(basePackage()).check(classes());
  }
}
