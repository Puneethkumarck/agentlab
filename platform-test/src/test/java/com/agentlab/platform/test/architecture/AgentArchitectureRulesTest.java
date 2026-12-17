package com.agentlab.platform.test.architecture;

import static com.agentlab.platform.test.architecture.AgentArchitectureRules.agentRules;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.evalHarnessIsAgentAndSpringFree;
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
  private static final String EVAL_FIXTURES = "com.agentlab.platform.eval.testfixture";

  @Test
  void shouldFailWhenEvalHarnessDependsOnAnAgent() {
    // given
    var classes = classesOf(EVAL_FIXTURES + ".agent");

    // when/then
    assertThatThrownBy(() -> evalHarnessIsAgentAndSpringFree().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("EvalUsesAgent")
        .hasMessageContaining("Question");
  }

  @Test
  void shouldFailWhenEvalHarnessDependsOnSpring() {
    // given
    var classes = classesOf(EVAL_FIXTURES + ".spring");

    // when/then
    assertThatThrownBy(() -> evalHarnessIsAgentAndSpringFree().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("EvalUsesSpring");
  }

  @Test
  void shouldPassWhenEvalHarnessDependsOnRunPackage() {
    // given
    var classes = classesOf(EVAL_FIXTURES + ".compliant");

    // when/then
    assertThatCode(() -> evalHarnessIsAgentAndSpringFree().check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenDomainDependsOnSpringAi() {
    assertViolation(
        "springaiindomain",
        AgentArchitectureRules::noSpringAiOrProviderSdkInDomainOrApplication,
        "ChatClientInDomain");
  }

  @Test
  void shouldFailWhenDomainDependsOnOpenAiSdk() {
    assertViolation(
        "openaiindomain",
        AgentArchitectureRules::noSpringAiOrProviderSdkInDomainOrApplication,
        "OpenAiInDomain");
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
    assertCompliant(AgentArchitectureRules::noSpringAiOrProviderSdkInDomainOrApplication);
  }

  @Test
  void shouldFailWhenDomainDependsOnPlatformOutsideRunPackage() {
    assertViolation(
        "advisorindomain",
        AgentArchitectureRules::domainUsesOnlyTheRunPackageOfThePlatform,
        "FixtureAdvisor");
  }

  @Test
  void shouldPassWhenDomainDependsOnRunPackage() {
    assertCompliant(AgentArchitectureRules::domainUsesOnlyTheRunPackageOfThePlatform);
  }

  @Test
  void shouldFailWhenRunPackageDependsOnSpringAi() {
    // given
    var classes = classesOf(RUN_FIXTURES + ".springai");

    // when/then
    assertThatThrownBy(() -> runPackageIsSpringFree().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("RunUsesSpringAi")
        .hasMessageContaining("ChatClient");
  }

  @Test
  void shouldFailWhenRunPackageDependsOnSpring() {
    // given
    var classes = classesOf(RUN_FIXTURES + ".spring");

    // when/then
    assertThatThrownBy(() -> runPackageIsSpringFree().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("RunUsesSpring")
        .hasMessageContaining("Component");
  }

  @Test
  void shouldPassWhenRunPackageIsPlainJava() {
    // given
    var classes = classesOf(RUN_FIXTURES + ".compliant");

    // when/then
    assertThatCode(() -> runPackageIsSpringFree().check(classes)).doesNotThrowAnyException();
  }

  @Test
  void shouldFailNamingBothClassesWhenDomainDependsOnInfrastructure() {
    assertViolation(
        "domainoninfrastructure",
        AgentArchitectureRules::layersRespectDependencyDirection,
        "domain.Question",
        "infrastructure.WikiClient");
  }

  @Test
  void shouldFailWhenControllerDependsOnInfrastructure() {
    assertViolation(
        "applicationoninfrastructure",
        AgentArchitectureRules::layersRespectDependencyDirection,
        "QuestionController",
        "WikiClient");
  }

  @Test
  void shouldFailWhenAnyApplicationClassDependsOnInfrastructure() {
    assertViolation(
        "applicationserviceoninfrastructure",
        AgentArchitectureRules::layersRespectDependencyDirection,
        "ResearchFacade",
        "WikiClient");
  }

  @Test
  void shouldFailWhenApplicationConfigDependsOnInfrastructure() {
    assertViolation(
        "configoninfrastructure",
        AgentArchitectureRules::layersRespectDependencyDirection,
        "EngineConfig",
        "WikiClient");
  }

  @Test
  void shouldPassWhenLayersDependOnlyInward() {
    assertCompliant(AgentArchitectureRules::layersRespectDependencyDirection);
  }

  @Test
  void shouldFailWhenDomainDependsOnJson() {
    assertViolation(
        "jsonindomain",
        AgentArchitectureRules::domainIsFrameworkFree,
        "ReportParser",
        "ObjectMapper");
  }

  @Test
  void shouldFailWhenDomainDependsOnSpringWeb() {
    assertViolation(
        "springwebindomain",
        AgentArchitectureRules::domainIsFrameworkFree,
        "FetchesPages",
        "RestClient");
  }

  @Test
  void shouldPassWhenDomainIsFrameworkFree() {
    assertCompliant(AgentArchitectureRules::domainIsFrameworkFree);
  }

  @Test
  void shouldFailWhenDomainUsesSpringBeyondWiring() {
    assertViolation(
        "springcontextindomain",
        AgentArchitectureRules::domainUsesSpringOnlyForWiringAndTransactions,
        "LooksUpBeans",
        "ApplicationContext");
  }

  @Test
  void shouldFailWhenDomainExceptionLivesOutsideExceptionsPackage() {
    assertViolation(
        "exceptionoutside",
        AgentArchitectureRules::domainExceptionsLiveInExceptionsPackage,
        "QuestionRejectedException");
  }

  @Test
  void shouldFailWhenDomainExceptionHasPublicConstructor() {
    assertViolation(
        "exceptionoutside",
        AgentArchitectureRules::domainExceptionConstructorsArePrivate,
        "QuestionRejectedException");
  }

  @Test
  void shouldFailWhenDomainUsesTransactionTypesBeyondAnnotations() {
    assertViolation(
        "transactionmanagerindomain",
        AgentArchitectureRules::domainUsesSpringOnlyForWiringAndTransactions,
        "ManagesTransactions",
        "PlatformTransactionManager");
  }

  @Test
  void shouldPassWhenDomainUsesStereotypesTransactionalAndValidation() {
    assertCompliant(AgentArchitectureRules::domainUsesSpringOnlyForWiringAndTransactions);
  }

  @Test
  void shouldFailWhenEntityIsOutsidePersistenceAdapters() {
    assertViolation(
        "entityoutsidedb", AgentArchitectureRules::entitiesStayInPersistenceAdapters, "CachedPage");
  }

  @Test
  void shouldPassWhenEntityIsInPersistenceAdapters() {
    assertCompliant(AgentArchitectureRules::entitiesStayInPersistenceAdapters);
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
    assertCompliant(AgentArchitectureRules::controllersStayInApplication);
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
    assertCompliant(AgentArchitectureRules::adaptersImplementDomainPorts);
  }

  @Test
  void shouldFailWhenClassUsesStandardStreams() {
    assertViolation("standardstreams", AgentArchitectureRules::generalCodingRules, "Printer");
  }

  @Test
  void shouldFailWhenClassUsesJavaUtilLogging() {
    assertViolation("javautillogging", AgentArchitectureRules::generalCodingRules, "Logs");
  }

  @Test
  void shouldFailWhenClassUsesFieldInjection() {
    assertViolation("fieldinjection", AgentArchitectureRules::generalCodingRules, "InjectedField");
  }

  @Test
  void shouldFailWhenClassThrowsGenericException() {
    assertViolation(
        "genericexception", AgentArchitectureRules::generalCodingRules, "ThrowsGeneric");
  }

  @Test
  void shouldCheckGeneralCodingRulesOnlyInsideBasePackage() {
    // given
    var classes = new ClassFileImporter().importPackages(FIXTURES);

    // when/then
    assertThatCode(() -> AgentArchitectureRules.generalCodingRules(COMPLIANT).check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenClassReadsFirstGenerationOfModelReply() {
    assertViolation(
        "modelreply",
        AgentArchitectureRules::modelRepliesReadThroughModelReplies,
        "ReadsFirstResult");
  }

  @Test
  void shouldFailWhenTestIsOutsidePackageOfItsClass() {
    assertViolation(
        "testpackage", AgentArchitectureRules::testsResideInPackageOfTheirClass, "ThingTest");
  }

  @Test
  void shouldPassAllAgentRulesOnCompliantModule() {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    agentRules(COMPLIANT)
        .forEach(rule -> assertThatCode(() -> rule.check(classes)).doesNotThrowAnyException());
  }

  @Test
  void shouldPassAllAgentRulesOnModuleWithNoClasses() {
    // given
    var base = FIXTURES + ".nothinghere";
    var none = classesOf(base);

    // when/then
    agentRules(base)
        .forEach(rule -> assertThatCode(() -> rule.check(none)).doesNotThrowAnyException());
  }

  private static void assertViolation(
      String fixture, Function<String, ArchRule> rule, String... named) {
    // given
    var base = FIXTURES + "." + fixture;
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() -> rule.apply(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll(named);
  }

  private static void assertCompliant(Function<String, ArchRule> rule) {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    assertThatCode(() -> rule.apply(COMPLIANT).check(classes)).doesNotThrowAnyException();
  }

  private static JavaClasses classesOf(String base) {
    return new ClassFileImporter().importPackages(base);
  }
}
