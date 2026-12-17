package com.agentlab.platform.test.architecture;

import static com.agentlab.platform.test.architecture.AgentArchitectureRules.adaptersImplementDomainPorts;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.controllersStayInApplication;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.domainExceptionConstructorsArePrivate;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.domainExceptionsLiveInExceptionsPackage;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.domainIsFrameworkFree;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.domainUsesOnlyTheRunPackageOfThePlatform;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.domainUsesSpringOnlyForWiringAndTransactions;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.entitiesStayInPersistenceAdapters;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.generalCodingRules;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.layersRespectDependencyDirection;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.noSpringAiOrProviderSdkInDomainOrApplication;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.testsResideInPackageOfTheirClass;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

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
  void shouldKeepDomainExceptionsInExceptionsPackage() {
    domainExceptionsLiveInExceptionsPackage(basePackage()).check(classes());
  }

  @Test
  void shouldBuildDomainExceptionsThroughStaticFactories() {
    domainExceptionConstructorsArePrivate(basePackage()).check(classes());
  }

  @Test
  void shouldFollowGeneralCodingRules() {
    generalCodingRules(basePackage()).check(classes());
  }

  protected JavaClasses classesWithTests() {
    return new ClassFileImporter().importPackages(basePackage());
  }

  @Test
  void shouldKeepTestsInPackageOfTheirClass() {
    testsResideInPackageOfTheirClass(basePackage()).check(classesWithTests());
  }
}
