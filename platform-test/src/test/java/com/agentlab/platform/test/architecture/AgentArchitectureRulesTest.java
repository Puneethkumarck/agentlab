package com.agentlab.platform.test.architecture;

import static com.agentlab.platform.test.architecture.AgentArchitectureRules.adaptersImplementDomainPorts;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.agentRules;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.controllersStayInApplication;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.domainIsFrameworkFree;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.domainUsesOnlyTheRunPackageOfThePlatform;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.domainUsesSpringOnlyForWiringAndTransactions;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.entitiesStayInPersistenceAdapters;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.layersRespectDependencyDirection;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.noSpringAiOrProviderSdkInDomainOrApplication;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.runPackageIsSpringFree;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

import java.util.function.Function;

import org.junit.jupiter.api.Test;

class AgentArchitectureRulesTest {

  private static final String FIXTURES = "com.agentlab.fixtures.architecture";
  private static final String COMPLIANT = FIXTURES + ".compliant";
  private static final String RUN_FIXTURES = "com.agentlab.platform.run.testfixture";

  @Test
  void shouldFailWhenDomainDependsOnSpringAi() {
    assertViolation(
        "springaiindomain",
        AgentArchitectureRules::noSpringAiOrProviderSdkInDomainOrApplication,
        "ChatClientInDomain");
  }

  @Test
  void shouldFailWhenApplicationConfigDependsOnProviderSdk() {
    assertViolation(
        "sdkinapplication",
        AgentArchitectureRules::noSpringAiOrProviderSdkInDomainOrApplication,
        "AnthropicConfig");
  }

  @Test
  void shouldPassWhenOnlyInfrastructureDependsOnSpringAi() {
    assertCompliant(noSpringAiOrProviderSdkInDomainOrApplication(COMPLIANT));
  }

  @Test
  void shouldFailWhenDomainDependsOnPlatformOutsideRunPackage() {
    assertViolation(
        "advisorindomain",
        AgentArchitectureRules::domainUsesOnlyTheRunPackageOfThePlatform,
        "UsesAdvisor");
  }

  @Test
  void shouldPassWhenDomainDependsOnRunPackage() {
    assertCompliant(domainUsesOnlyTheRunPackageOfThePlatform(COMPLIANT));
  }

  @Test
  void shouldFailWhenRunPackageDependsOnSpringAi() {
    assertThatThrownBy(() -> runPackageIsSpringFree().check(classesOf(RUN_FIXTURES + ".springai")))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("RunUsesSpringAi");
  }

  @Test
  void shouldFailWhenRunPackageDependsOnSpring() {
    assertThatThrownBy(() -> runPackageIsSpringFree().check(classesOf(RUN_FIXTURES + ".spring")))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("RunUsesSpring");
  }

  @Test
  void shouldPassWhenRunPackageIsPlainJava() {
    assertThatCode(() -> runPackageIsSpringFree().check(classesOf(RUN_FIXTURES + ".compliant")))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenDomainDependsOnInfrastructure() {
    assertViolation(
        "domainoninfrastructure",
        AgentArchitectureRules::layersRespectDependencyDirection,
        "Question");
  }

  @Test
  void shouldFailWhenApplicationDependsOnInfrastructure() {
    assertViolation(
        "applicationoninfrastructure",
        AgentArchitectureRules::layersRespectDependencyDirection,
        "QuestionController");
  }

  @Test
  void shouldPassWhenLayersDependOnlyInward() {
    assertCompliant(layersRespectDependencyDirection(COMPLIANT));
  }

  @Test
  void shouldFailWhenDomainDependsOnJson() {
    assertViolation("jsonindomain", AgentArchitectureRules::domainIsFrameworkFree, "ReportParser");
  }

  @Test
  void shouldPassWhenDomainIsFrameworkFree() {
    assertCompliant(domainIsFrameworkFree(COMPLIANT));
  }

  @Test
  void shouldFailWhenDomainUsesSpringBeyondWiring() {
    assertViolation(
        "springcontextindomain",
        AgentArchitectureRules::domainUsesSpringOnlyForWiringAndTransactions,
        "LooksUpBeans");
  }

  @Test
  void shouldPassWhenDomainUsesSpringStereotypes() {
    assertCompliant(domainUsesSpringOnlyForWiringAndTransactions(COMPLIANT));
  }

  @Test
  void shouldFailWhenEntityIsOutsidePersistenceAdapters() {
    assertViolation(
        "entityoutsidedb", AgentArchitectureRules::entitiesStayInPersistenceAdapters, "CachedPage");
  }

  @Test
  void shouldPassWhenEntityIsInPersistenceAdapters() {
    assertCompliant(entitiesStayInPersistenceAdapters(COMPLIANT));
  }

  @Test
  void shouldFailWhenControllerIsOutsideApplication() {
    assertViolation(
        "controlleroutside",
        AgentArchitectureRules::controllersStayInApplication,
        "QuestionController");
  }

  @Test
  void shouldPassWhenControllerIsInApplication() {
    assertCompliant(controllersStayInApplication(COMPLIANT));
  }

  @Test
  void shouldFailWhenAdapterImplementsNoDomainPort() {
    assertViolation(
        "adapterwithoutport",
        AgentArchitectureRules::adaptersImplementDomainPorts,
        "WeatherAdapter");
  }

  @Test
  void shouldPassWhenAdapterImplementsDomainPort() {
    assertCompliant(adaptersImplementDomainPorts(COMPLIANT));
  }

  @Test
  void shouldFailWhenClassUsesStandardStreams() {
    assertViolation("standardstreams", AgentArchitectureRules::generalCodingRules, "Printer");
  }

  @Test
  void shouldPassAllAgentRulesOnCompliantModule() {
    agentRules(COMPLIANT).forEach(AgentArchitectureRulesTest::assertCompliant);
  }

  @Test
  void shouldPassAllAgentRulesOnModuleWithNoClasses() {
    var base = FIXTURES + ".nothinghere";
    var none = classesOf(base);

    agentRules(base)
        .forEach(rule -> assertThatCode(() -> rule.check(none)).doesNotThrowAnyException());
  }

  private static void assertViolation(
      String fixture, Function<String, ArchRule> rule, String offender) {
    var base = FIXTURES + "." + fixture;

    assertThatThrownBy(() -> rule.apply(base).check(classesOf(base)))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining(base)
        .hasMessageContaining(offender);
  }

  private static void assertCompliant(ArchRule rule) {
    assertThatCode(() -> rule.check(classesOf(COMPLIANT))).doesNotThrowAnyException();
  }

  private static JavaClasses classesOf(String base) {
    return new ClassFileImporter().importPackages(base);
  }
}
