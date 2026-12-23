package com.agentlab.platform.test.architecture;

import static com.agentlab.platform.test.architecture.AgentArchitectureRules.agentRules;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.evalHarnessIsAgentAndSpringFree;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.evalJudgeIsAgentFree;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.runPackageIsSpringFree;
import static com.agentlab.platform.test.architecture.AgentArchitectureRules.slackLibraryIsAgentFree;
import static com.agentlab.platform.test.architecture.ArchitectureFixtures.classesOf;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AgentArchitectureRulesTest {

  private static final String FIXTURES = "com.agentlab.fixtures.architecture";
  private static final String COMPLIANT = FIXTURES + ".compliant";
  private static final String NOTHING_HERE = FIXTURES + ".nothinghere";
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
  void shouldFailWhenJudgeDependsOnAgentCode() {
    // given
    var classes = classesOf("com.agentlab.platform.judge.testfixture.agent");

    // when/then
    assertThatThrownBy(() -> evalJudgeIsAgentFree().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("JudgeUsesAgent")
        .hasMessageContaining("Question");
  }

  @Test
  void shouldPassWhenJudgeDependsOnPlatformPackages() {
    // given
    var classes = classesOf("com.agentlab.platform.judge.testfixture.compliant");

    // when/then
    assertThatCode(() -> evalJudgeIsAgentFree().check(classes)).doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenSlackLibraryDependsOnAnAgent() {
    // given
    var classes = classesOf("com.agentlab.platform.slack.testfixture.agent");

    // when/then
    assertThatThrownBy(() -> slackLibraryIsAgentFree().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("SlackUsesAgent")
        .hasMessageContaining("Question");
  }

  @Test
  void shouldFailWhenSlackLibraryDependsOnSpringAi() {
    // given
    var classes = classesOf("com.agentlab.platform.slack.testfixture.springai");

    // when/then
    assertThatThrownBy(() -> slackLibraryIsAgentFree().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("SlackUsesSpringAi");
  }

  @Test
  void shouldPassWhenSlackLibraryDependsOnItselfAndSpring() {
    // given
    var classes = classesOf("com.agentlab.platform.slack.testfixture.compliant");

    // when/then
    assertThatCode(() -> slackLibraryIsAgentFree().check(classes)).doesNotThrowAnyException();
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
  void shouldCheckGeneralCodingRulesOnlyInsideBasePackage() {
    // given
    var classes = new ClassFileImporter().importPackages(FIXTURES);

    // when/then
    assertThatCode(() -> AgentArchitectureRules.generalCodingRules(COMPLIANT).check(classes))
        .doesNotThrowAnyException();
  }

  @ParameterizedTest
  @MethodSource("violations")
  void shouldFailWhenFixtureBreaksRule(
      String fixture, Function<String, ArchRule> rule, List<String> named) {
    // given
    var base = FIXTURES + "." + fixture;
    var classes = classesOf(base);

    // when/then
    assertThatThrownBy(() -> rule.apply(base).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("was violated")
        .hasMessageContainingAll(named.toArray(String[]::new));
  }

  @ParameterizedTest
  @MethodSource("rulesPassingOnCompliantModule")
  void shouldPassRuleOnCompliantModule(Function<String, ArchRule> rule) {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    assertThatCode(() -> rule.apply(COMPLIANT).check(classes)).doesNotThrowAnyException();
  }

  @ParameterizedTest
  @MethodSource("agentRulesOnCompliantModule")
  void shouldPassEveryAgentRuleOnCompliantModule(ArchRule rule) {
    // given
    var classes = classesOf(COMPLIANT);

    // when/then
    assertThatCode(() -> rule.check(classes)).doesNotThrowAnyException();
  }

  @ParameterizedTest
  @MethodSource("agentRulesOnModuleWithNoClasses")
  void shouldPassEveryAgentRuleOnModuleWithNoClasses(ArchRule rule) {
    // given
    var none = classesOf(NOTHING_HERE);

    // when/then
    assertThatCode(() -> rule.check(none)).doesNotThrowAnyException();
  }

  static Stream<Arguments> violations() {
    return Stream.of(
        argumentSet(
            "shouldFailWhenDomainDependsOnJson",
            "jsonindomain",
            (Function<String, ArchRule>) AgentArchitectureRules::domainIsFrameworkFree,
            List.of("ReportParser", "ObjectMapper")),
        argumentSet(
            "shouldFailWhenDomainDependsOnSpringWeb",
            "springwebindomain",
            (Function<String, ArchRule>) AgentArchitectureRules::domainIsFrameworkFree,
            List.of("FetchesPages", "RestClient")),
        argumentSet(
            "shouldFailWhenClassUsesStandardStreams",
            "standardstreams",
            (Function<String, ArchRule>) AgentArchitectureRules::generalCodingRules,
            List.of("Printer")),
        argumentSet(
            "shouldFailWhenClassUsesJavaUtilLogging",
            "javautillogging",
            (Function<String, ArchRule>) AgentArchitectureRules::generalCodingRules,
            List.of("Logs")),
        argumentSet(
            "shouldFailWhenClassUsesFieldInjection",
            "fieldinjection",
            (Function<String, ArchRule>) AgentArchitectureRules::generalCodingRules,
            List.of("InjectedField")),
        argumentSet(
            "shouldFailWhenClassThrowsGenericException",
            "genericexception",
            (Function<String, ArchRule>) AgentArchitectureRules::generalCodingRules,
            List.of("ThrowsGeneric")),
        argumentSet(
            "shouldFailWhenDomainDependsOnSpringAi",
            "springaiindomain",
            (Function<String, ArchRule>)
                AgentArchitectureRules::noSpringAiOrProviderSdkInDomainOrApplication,
            List.of("ChatClientInDomain")),
        argumentSet(
            "shouldFailWhenDomainDependsOnOpenAiSdk",
            "openaiindomain",
            (Function<String, ArchRule>)
                AgentArchitectureRules::noSpringAiOrProviderSdkInDomainOrApplication,
            List.of("OpenAiInDomain")),
        argumentSet(
            "shouldFailWhenApplicationConfigDependsOnProviderSdk",
            "sdkinapplication",
            (Function<String, ArchRule>)
                AgentArchitectureRules::noSpringAiOrProviderSdkInDomainOrApplication,
            List.of("AnthropicConfig")),
        argumentSet(
            "shouldFailWhenDomainDependsOnLangGraph4j",
            "langgraphindomain",
            (Function<String, ArchRule>) AgentArchitectureRules::noLangGraph4jInDomainOrApplication,
            List.of("GraphInDomain")),
        argumentSet(
            "shouldFailWhenApplicationConfigDependsOnLangGraph4j",
            "langgraphinapplication",
            (Function<String, ArchRule>) AgentArchitectureRules::noLangGraph4jInDomainOrApplication,
            List.of("GraphInApplication")),
        argumentSet(
            "shouldFailWhenDomainDependsOnPlatformOutsideRunPackage",
            "advisorindomain",
            (Function<String, ArchRule>)
                AgentArchitectureRules::domainUsesOnlyTheRunPackageOfThePlatform,
            List.of("FixtureAdvisor")),
        argumentSet(
            "shouldFailNamingBothClassesWhenDomainDependsOnInfrastructure",
            "domainoninfrastructure",
            (Function<String, ArchRule>) AgentArchitectureRules::layersRespectDependencyDirection,
            List.of("domain.Question", "infrastructure.WikiClient")),
        argumentSet(
            "shouldFailWhenControllerDependsOnInfrastructure",
            "applicationoninfrastructure",
            (Function<String, ArchRule>) AgentArchitectureRules::layersRespectDependencyDirection,
            List.of("QuestionController", "WikiClient")),
        argumentSet(
            "shouldFailWhenAnyApplicationClassDependsOnInfrastructure",
            "applicationserviceoninfrastructure",
            (Function<String, ArchRule>) AgentArchitectureRules::layersRespectDependencyDirection,
            List.of("ResearchFacade", "WikiClient")),
        argumentSet(
            "shouldFailWhenApplicationConfigDependsOnInfrastructure",
            "configoninfrastructure",
            (Function<String, ArchRule>) AgentArchitectureRules::layersRespectDependencyDirection,
            List.of("EngineConfig", "WikiClient")),
        argumentSet(
            "shouldFailWhenDomainUsesSpringBeyondWiring",
            "springcontextindomain",
            (Function<String, ArchRule>)
                AgentArchitectureRules::domainUsesSpringOnlyForWiringAndTransactions,
            List.of("LooksUpBeans", "ApplicationContext")),
        argumentSet(
            "shouldFailWhenDomainExceptionLivesOutsideExceptionsPackage",
            "exceptionoutside",
            (Function<String, ArchRule>)
                AgentArchitectureRules::domainExceptionsLiveInExceptionsPackage,
            List.of("QuestionRejectedException")),
        argumentSet(
            "shouldFailWhenDomainExceptionHasPublicConstructor",
            "exceptionoutside",
            (Function<String, ArchRule>)
                AgentArchitectureRules::domainExceptionConstructorsArePrivate,
            List.of("QuestionRejectedException")),
        argumentSet(
            "shouldFailWhenDomainUsesTransactionTypesBeyondAnnotations",
            "transactionmanagerindomain",
            (Function<String, ArchRule>)
                AgentArchitectureRules::domainUsesSpringOnlyForWiringAndTransactions,
            List.of("ManagesTransactions", "PlatformTransactionManager")),
        argumentSet(
            "shouldFailWhenEntityIsOutsidePersistenceAdapters",
            "entityoutsidedb",
            (Function<String, ArchRule>) AgentArchitectureRules::entitiesStayInPersistenceAdapters,
            List.of("CachedPage")),
        argumentSet(
            "shouldFailWhenControllerIsOutsideApplication",
            "controlleroutside",
            (Function<String, ArchRule>) AgentArchitectureRules::controllersStayInApplication,
            List.of("QuestionController")),
        argumentSet(
            "shouldFailWhenAdapterImplementsNoDomainPort",
            "adapterwithoutport",
            (Function<String, ArchRule>) AgentArchitectureRules::adaptersImplementDomainPorts,
            List.of("WeatherAdapter")),
        argumentSet(
            "shouldFailWhenClassReadsFirstGenerationOfModelReply",
            "modelreply",
            (Function<String, ArchRule>)
                AgentArchitectureRules::modelRepliesReadThroughModelReplies,
            List.of("ReadsFirstResult")),
        argumentSet(
            "shouldFailWhenAgentBuildsToolsStraightFromSpringAi",
            "toolsfromspringai",
            (Function<String, ArchRule>) AgentArchitectureRules::toolsBuiltThroughAgentTools,
            List.of(
                "BuildsToolsDirectly",
                "BuildsProviderDirectly",
                "ReferencesToolCallbacks",
                "PassesToolObjectToChatClient",
                "SetsDefaultToolObject",
                "RequestSpec.toolCallbacks([Lorg.springframework.ai.tool.ToolCallback;)",
                "RequestSpec.toolCallbacks(java.util.List)",
                "RequestSpec.toolCallbacks([Lorg.springframework.ai.tool.ToolCallbackProvider;)",
                "Builder.defaultToolCallbacks([Lorg.springframework.ai.tool.ToolCallback;)",
                "Builder.defaultToolCallbacks(java.util.List)",
                "Builder.defaultToolCallbacks([Lorg.springframework.ai.tool.ToolCallbackProvider;)",
                "AgentTools.passTo")),
        argumentSet(
            "shouldFailWhenAgentBuildsAFunctionToolCallback",
            "functiontool",
            (Function<String, ArchRule>) AgentArchitectureRules::toolsAreNotFunctionCallbacks,
            List.of("BuildsFunctionTool", "AgentTools.from", "FinalAnswerCallback")),
        argumentSet(
            "shouldFailWhenTestIsOutsidePackageOfItsClass",
            "testpackage",
            (Function<String, ArchRule>) AgentArchitectureRules::testsResideInPackageOfTheirClass,
            List.of("ThingTest")));
  }

  static Stream<Arguments> rulesPassingOnCompliantModule() {
    return Stream.of(
        argumentSet(
            "shouldPassWhenDomainIsFrameworkFree",
            (Function<String, ArchRule>) AgentArchitectureRules::domainIsFrameworkFree),
        argumentSet(
            "shouldPassWhenOnlyInfrastructureDependsOnSpringAi",
            (Function<String, ArchRule>)
                AgentArchitectureRules::noSpringAiOrProviderSdkInDomainOrApplication),
        argumentSet(
            "shouldPassWhenDomainDependsOnRunPackage",
            (Function<String, ArchRule>)
                AgentArchitectureRules::domainUsesOnlyTheRunPackageOfThePlatform),
        argumentSet(
            "shouldPassWhenLayersDependOnlyInward",
            (Function<String, ArchRule>) AgentArchitectureRules::layersRespectDependencyDirection),
        argumentSet(
            "shouldPassWhenDomainUsesStereotypesTransactionalAndValidation",
            (Function<String, ArchRule>)
                AgentArchitectureRules::domainUsesSpringOnlyForWiringAndTransactions),
        argumentSet(
            "shouldPassWhenEntityIsInPersistenceAdapters",
            (Function<String, ArchRule>) AgentArchitectureRules::entitiesStayInPersistenceAdapters),
        argumentSet(
            "shouldPassWhenControllerIsInApplication",
            (Function<String, ArchRule>) AgentArchitectureRules::controllersStayInApplication),
        argumentSet(
            "shouldPassWhenAdapterImplementsDomainPort",
            (Function<String, ArchRule>) AgentArchitectureRules::adaptersImplementDomainPorts));
  }

  static Stream<Arguments> agentRulesOnCompliantModule() {
    return agentRules(COMPLIANT).stream().map(rule -> argumentSet(rule.getDescription(), rule));
  }

  static Stream<Arguments> agentRulesOnModuleWithNoClasses() {
    return agentRules(NOTHING_HERE).stream().map(rule -> argumentSet(rule.getDescription(), rule));
  }
}
