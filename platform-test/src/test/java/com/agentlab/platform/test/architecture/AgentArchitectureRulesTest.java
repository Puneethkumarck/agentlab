package com.agentlab.platform.test.architecture;

import static com.agentlab.platform.test.architecture.AgentArchitectureRules.agentRules;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.evalHarnessIsAgentAndSpringFree;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.runPackageIsSpringFree;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;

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
    // given
    var base = FIXTURES + ".springaiindomain";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() ->
            AgentArchitectureRules.noSpringAiOrProviderSdkInDomainOrApplication(base)
                .check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("ChatClientInDomain");
  }

  @Test
  void shouldFailWhenDomainDependsOnOpenAiSdk() {
    // given
    var base = FIXTURES + ".openaiindomain";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() ->
            AgentArchitectureRules.noSpringAiOrProviderSdkInDomainOrApplication(base)
                .check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("OpenAiInDomain");
  }

  @Test
  void shouldFailWhenApplicationConfigDependsOnProviderSdk() {
    // given
    var base = FIXTURES + ".sdkinapplication";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() ->
            AgentArchitectureRules.noSpringAiOrProviderSdkInDomainOrApplication(base)
                .check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("AnthropicConfig");
  }

  @Test
  void shouldPassWhenOnlyInfrastructureDependsOnSpringAi() {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    assertThatCode(() ->
            AgentArchitectureRules.noSpringAiOrProviderSdkInDomainOrApplication(COMPLIANT)
                .check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenDomainDependsOnPlatformOutsideRunPackage() {
    // given
    var base = FIXTURES + ".advisorindomain";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() ->
            AgentArchitectureRules.domainUsesOnlyTheRunPackageOfThePlatform(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("FixtureAdvisor");
  }

  @Test
  void shouldPassWhenDomainDependsOnRunPackage() {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    assertThatCode(() ->
            AgentArchitectureRules.domainUsesOnlyTheRunPackageOfThePlatform(COMPLIANT)
                .check(classes))
        .doesNotThrowAnyException();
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
    // given
    var base = FIXTURES + ".domainoninfrastructure";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(
            () -> AgentArchitectureRules.layersRespectDependencyDirection(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("domain.Question", "infrastructure.WikiClient");
  }

  @Test
  void shouldFailWhenControllerDependsOnInfrastructure() {
    // given
    var base = FIXTURES + ".applicationoninfrastructure";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(
            () -> AgentArchitectureRules.layersRespectDependencyDirection(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("QuestionController", "WikiClient");
  }

  @Test
  void shouldFailWhenAnyApplicationClassDependsOnInfrastructure() {
    // given
    var base = FIXTURES + ".applicationserviceoninfrastructure";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(
            () -> AgentArchitectureRules.layersRespectDependencyDirection(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("ResearchFacade", "WikiClient");
  }

  @Test
  void shouldFailWhenApplicationConfigDependsOnInfrastructure() {
    // given
    var base = FIXTURES + ".configoninfrastructure";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(
            () -> AgentArchitectureRules.layersRespectDependencyDirection(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("EngineConfig", "WikiClient");
  }

  @Test
  void shouldPassWhenLayersDependOnlyInward() {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    assertThatCode(
            () -> AgentArchitectureRules.layersRespectDependencyDirection(COMPLIANT).check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenDomainDependsOnJson() {
    // given
    var base = FIXTURES + ".jsonindomain";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() -> AgentArchitectureRules.domainIsFrameworkFree(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("ReportParser", "ObjectMapper");
  }

  @Test
  void shouldFailWhenDomainDependsOnSpringWeb() {
    // given
    var base = FIXTURES + ".springwebindomain";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() -> AgentArchitectureRules.domainIsFrameworkFree(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("FetchesPages", "RestClient");
  }

  @Test
  void shouldPassWhenDomainIsFrameworkFree() {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    assertThatCode(() -> AgentArchitectureRules.domainIsFrameworkFree(COMPLIANT).check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenDomainUsesSpringBeyondWiring() {
    // given
    var base = FIXTURES + ".springcontextindomain";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() ->
            AgentArchitectureRules.domainUsesSpringOnlyForWiringAndTransactions(base)
                .check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("LooksUpBeans", "ApplicationContext");
  }

  @Test
  void shouldFailWhenDomainExceptionLivesOutsideExceptionsPackage() {
    // given
    var base = FIXTURES + ".exceptionoutside";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() ->
            AgentArchitectureRules.domainExceptionsLiveInExceptionsPackage(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("QuestionRejectedException");
  }

  @Test
  void shouldFailWhenDomainExceptionHasPublicConstructor() {
    // given
    var base = FIXTURES + ".exceptionoutside";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(
            () -> AgentArchitectureRules.domainExceptionConstructorsArePrivate(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("QuestionRejectedException");
  }

  @Test
  void shouldFailWhenDomainUsesTransactionTypesBeyondAnnotations() {
    // given
    var base = FIXTURES + ".transactionmanagerindomain";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() ->
            AgentArchitectureRules.domainUsesSpringOnlyForWiringAndTransactions(base)
                .check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("ManagesTransactions", "PlatformTransactionManager");
  }

  @Test
  void shouldPassWhenDomainUsesStereotypesTransactionalAndValidation() {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    assertThatCode(() ->
            AgentArchitectureRules.domainUsesSpringOnlyForWiringAndTransactions(COMPLIANT)
                .check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenEntityIsOutsidePersistenceAdapters() {
    // given
    var base = FIXTURES + ".entityoutsidedb";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(
            () -> AgentArchitectureRules.entitiesStayInPersistenceAdapters(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("CachedPage");
  }

  @Test
  void shouldPassWhenEntityIsInPersistenceAdapters() {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    assertThatCode(() ->
            AgentArchitectureRules.entitiesStayInPersistenceAdapters(COMPLIANT).check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenControllerIsOutsideApplication() {
    // given
    var base = FIXTURES + ".controlleroutside";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(
            () -> AgentArchitectureRules.controllersStayInApplication(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("QuestionController");
  }

  @Test
  void shouldPassWhenControllerIsInApplication() {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    assertThatCode(
            () -> AgentArchitectureRules.controllersStayInApplication(COMPLIANT).check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenAdapterImplementsNoDomainPort() {
    // given
    var base = FIXTURES + ".adapterwithoutport";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(
            () -> AgentArchitectureRules.adaptersImplementDomainPorts(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("WeatherAdapter");
  }

  @Test
  void shouldPassWhenAdapterImplementsDomainPort() {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    assertThatCode(
            () -> AgentArchitectureRules.adaptersImplementDomainPorts(COMPLIANT).check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenClassUsesStandardStreams() {
    // given
    var base = FIXTURES + ".standardstreams";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() -> AgentArchitectureRules.generalCodingRules(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("Printer");
  }

  @Test
  void shouldFailWhenClassUsesJavaUtilLogging() {
    // given
    var base = FIXTURES + ".javautillogging";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() -> AgentArchitectureRules.generalCodingRules(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("Logs");
  }

  @Test
  void shouldFailWhenClassUsesFieldInjection() {
    // given
    var base = FIXTURES + ".fieldinjection";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() -> AgentArchitectureRules.generalCodingRules(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("InjectedField");
  }

  @Test
  void shouldFailWhenClassThrowsGenericException() {
    // given
    var base = FIXTURES + ".genericexception";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() -> AgentArchitectureRules.generalCodingRules(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("ThrowsGeneric");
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
    // given
    var base = FIXTURES + ".modelreply";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(
            () -> AgentArchitectureRules.modelRepliesReadThroughModelReplies(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("ReadsFirstResult");
  }

  @Test
  void shouldFailWhenTestIsOutsidePackageOfItsClass() {
    // given
    var base = FIXTURES + ".testpackage";
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(
            () -> AgentArchitectureRules.testsResideInPackageOfTheirClass(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll("ThingTest");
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

  private static JavaClasses classesOf(String base) {
    return new ClassFileImporter().importPackages(base);
  }
}
