package com.agentlab.platform.test.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackages;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.constructors;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.GeneralCodingRules.ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.BE_ANNOTATED_WITH_AN_INJECTION_ANNOTATION;
import static com.tngtech.archunit.library.GeneralCodingRules.THROW_GENERIC_EXCEPTIONS;
import static com.tngtech.archunit.library.GeneralCodingRules.USE_JAVA_UTIL_LOGGING;
import static com.tngtech.archunit.library.GeneralCodingRules.testClassesShouldResideInTheSamePackageAsImplementation;
import static lombok.AccessLevel.PRIVATE;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class AgentArchitectureRules {

  public static final String RUN_PACKAGE = "com.agentlab.platform.run";

  public static final String EVAL_PACKAGE = "com.agentlab.platform.eval";
  public static final String JUDGE_PACKAGE = "com.agentlab.platform.judge";

  public static final String SLACK_PACKAGE = "com.agentlab.platform.slack";

  private static final String PLATFORM_PACKAGE = "com.agentlab.platform";

  private static final String CHAT_RESPONSE = "org.springframework.ai.chat.model.ChatResponse";
  private static final String TOOL_CALLBACKS = "org.springframework.ai.support.ToolCallbacks";
  private static final String METHOD_TOOL_CALLBACK_PROVIDER =
      "org.springframework.ai.tool.method.MethodToolCallbackProvider";
  private static final String FUNCTION_TOOL_CALLBACK =
      "org.springframework.ai.tool.function.FunctionToolCallback";
  private static final String CHAT_CLIENT_REQUEST =
      "org.springframework.ai.chat.client.ChatClient$ChatClientRequestSpec";
  private static final String CHAT_CLIENT_BUILDER =
      "org.springframework.ai.chat.client.ChatClient$Builder";

  private static final String[] SPRING_AI_AND_PROVIDER_SDKS = {
    "org.springframework.ai..", "com.anthropic..", "com.openai.."
  };

  private static final String[] FRAMEWORKS_OUTSIDE_THE_DOMAIN = {
    "jakarta.persistence..",
    "org.springframework.web..",
    "org.springframework.cloud..",
    "org.springframework.messaging..",
    "org.springframework.kafka..",
    "org.springframework.data..",
    "io.awspring..",
    "io.namastack..",
    "feign..",
    "com.fasterxml.jackson..",
    "tools.jackson.."
  };

  public static List<ArchRule> agentRules(String base) {
    return List.of(
        layersRespectDependencyDirection(base),
        domainIsFrameworkFree(base),
        domainUsesSpringOnlyForWiringAndTransactions(base),
        noSpringAiOrProviderSdkInDomainOrApplication(base),
        noLangGraph4jInDomainOrApplication(base),
        domainUsesOnlyTheRunPackageOfThePlatform(base),
        entitiesStayInPersistenceAdapters(base),
        controllersStayInApplication(base),
        adaptersImplementDomainPorts(base),
        domainExceptionsLiveInExceptionsPackage(base),
        domainExceptionConstructorsArePrivate(base),
        modelRepliesReadThroughModelReplies(base),
        toolsBuiltThroughAgentTools(base),
        toolsAreNotFunctionCallbacks(base),
        generalCodingRules(base));
  }

  public static ArchRule layersRespectDependencyDirection(String base) {
    return layeredArchitecture()
        .consideringOnlyDependenciesInLayers()
        .withOptionalLayers(true)
        .layer("CONTRACTS")
        .definedBy(base + ".api.model..")
        .layer("CONFIG")
        .definedBy(base + ".application.config..")
        .layer("APPLICATION")
        .definedBy(
            resideInAPackage(base + ".application..")
                .and(resideOutsideOfPackage(base + ".application.config..")))
        .layer("DOMAIN")
        .definedBy(base + ".domain..")
        .layer("INFRASTRUCTURE")
        .definedBy(base + ".infrastructure..")
        .whereLayer("CONTRACTS")
        .mayNotAccessAnyLayer()
        .whereLayer("CONFIG")
        .mayOnlyAccessLayers("CONTRACTS", "APPLICATION", "DOMAIN")
        .whereLayer("DOMAIN")
        .mayNotAccessAnyLayer()
        .whereLayer("APPLICATION")
        .mayOnlyAccessLayers("CONTRACTS", "CONFIG", "DOMAIN")
        .whereLayer("INFRASTRUCTURE")
        .mayOnlyAccessLayers("CONTRACTS", "CONFIG", "DOMAIN")
        .allowEmptyShould(true);
  }

  public static ArchRule domainIsFrameworkFree(String base) {
    return noClasses()
        .that()
        .resideInAPackage(base + ".domain..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(FRAMEWORKS_OUTSIDE_THE_DOMAIN)
        .allowEmptyShould(true);
  }

  public static ArchRule domainUsesSpringOnlyForWiringAndTransactions(String base) {
    return noClasses()
        .that()
        .resideInAPackage(base + ".domain..")
        .should()
        .dependOnClassesThat(
            resideInAPackage("org.springframework..")
                .and(
                    resideOutsideOfPackages(
                        "org.springframework.stereotype..",
                        "org.springframework.transaction.annotation..")))
        .allowEmptyShould(true);
  }

  public static ArchRule noSpringAiOrProviderSdkInDomainOrApplication(String base) {
    return noClasses()
        .that()
        .resideInAnyPackage(base + ".domain..", base + ".application..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(SPRING_AI_AND_PROVIDER_SDKS)
        .because("AG-H1: Spring AI and provider SDKs belong in infrastructure")
        .allowEmptyShould(true);
  }

  public static ArchRule noLangGraph4jInDomainOrApplication(String base) {
    return noClasses()
        .that()
        .resideInAnyPackage(base + ".domain..", base + ".application..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("org.bsc.langgraph4j..")
        .because("AG-H1: LangGraph4j belongs in infrastructure, like Spring AI")
        .allowEmptyShould(true);
  }

  public static ArchRule domainUsesOnlyTheRunPackageOfThePlatform(String base) {
    return noClasses()
        .that()
        .resideInAPackage(base + ".domain..")
        .should()
        .dependOnClassesThat(
            resideInAPackage(PLATFORM_PACKAGE + "..")
                .and(resideOutsideOfPackages(RUN_PACKAGE + "..")))
        .because("AG-H1: the rest of platform-core is Spring AI advisors, for infrastructure")
        .allowEmptyShould(true);
  }

  public static ArchRule runPackageIsSpringFree() {
    return noClasses()
        .that()
        .resideInAPackage(RUN_PACKAGE + "..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("org.springframework..")
        .because("AG-H1: the domain and the advisors both use the run package")
        .allowEmptyShould(true);
  }

  public static ArchRule evalHarnessIsAgentAndSpringFree() {
    return noClasses()
        .that()
        .resideInAPackage(EVAL_PACKAGE + "..")
        .should()
        .dependOnClassesThat(
            resideInAPackage("org.springframework..")
                .or(
                    resideInAPackage("com.agentlab..")
                        .and(resideOutsideOfPackages(EVAL_PACKAGE + "..", RUN_PACKAGE + ".."))))
        .because("AG-E4: one harness serves every agent through its target, so it names none")
        .allowEmptyShould(true);
  }

  public static ArchRule evalJudgeIsAgentFree() {
    return noClasses()
        .that()
        .resideInAPackage(JUDGE_PACKAGE + "..")
        .should()
        .dependOnClassesThat(
            resideInAPackage("com.agentlab..")
                .and(
                    resideOutsideOfPackages(
                        JUDGE_PACKAGE + "..",
                        EVAL_PACKAGE + "..",
                        RUN_PACKAGE + "..",
                        "com.agentlab.platform.prompt..",
                        "com.agentlab.platform.guard..",
                        "com.agentlab.platform.advisor..")))
        .because("AG-E4: the judge serves every agent's eval, so it names none")
        .allowEmptyShould(true);
  }

  public static ArchRule slackLibraryIsAgentFree() {
    return noClasses()
        .that()
        .resideInAPackage(SLACK_PACKAGE + "..")
        .should()
        .dependOnClassesThat(
            resideInAPackage("org.springframework.ai..")
                .or(
                    resideInAPackage("com.agentlab..")
                        .and(resideOutsideOfPackage(SLACK_PACKAGE + ".."))))
        .because("one Slack library serves every agent, so it names none")
        .allowEmptyShould(true);
  }

  public static ArchRule entitiesStayInPersistenceAdapters(String base) {
    return classes()
        .that()
        .areAnnotatedWith("jakarta.persistence.Entity")
        .should()
        .resideInAPackage(base + ".infrastructure.db..")
        .allowEmptyShould(true);
  }

  public static ArchRule controllersStayInApplication(String base) {
    return classes()
        .that()
        .areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
        .should()
        .resideInAPackage(base + ".application.controller..")
        .allowEmptyShould(true);
  }

  public static ArchRule adaptersImplementDomainPorts(String base) {
    return classes()
        .that()
        .resideInAPackage(base + ".infrastructure..")
        .and()
        .haveSimpleNameEndingWith("Adapter")
        .should()
        .implement(
            describe(
                "a domain port",
                (JavaClass port) -> port.getPackageName().startsWith(base + ".domain")))
        .allowEmptyShould(true);
  }

  public static ArchRule domainExceptionsLiveInExceptionsPackage(String base) {
    return classes()
        .that()
        .resideInAPackage(base + ".domain..")
        .and()
        .areAssignableTo(Throwable.class)
        .should()
        .resideInAPackage(base + ".domain.exceptions..")
        .allowEmptyShould(true);
  }

  public static ArchRule domainExceptionConstructorsArePrivate(String base) {
    return constructors()
        .that()
        .areDeclaredInClassesThat()
        .resideInAPackage(base + ".domain..")
        .and()
        .areDeclaredInClassesThat()
        .areAssignableTo(Throwable.class)
        .and()
        .areDeclaredInClassesThat()
        .doNotHaveModifier(JavaModifier.ABSTRACT)
        .should()
        .bePrivate()
        .allowEmptyShould(true);
  }

  public static ArchRule generalCodingRules(String base) {
    var inModule = base + "..";
    return CompositeArchRule.of(
            noClasses().that().resideInAPackage(inModule).should(ACCESS_STANDARD_STREAMS))
        .and(noClasses().that().resideInAPackage(inModule).should(USE_JAVA_UTIL_LOGGING))
        .and(
            noFields()
                .that()
                .areDeclaredInClassesThat()
                .resideInAPackage(inModule)
                .should(BE_ANNOTATED_WITH_AN_INJECTION_ANNOTATION)
                .as("no classes should use field injection"))
        .and(noClasses().that().resideInAPackage(inModule).should(THROW_GENERIC_EXCEPTIONS))
        .allowEmptyShould(true);
  }

  public static ArchRule modelRepliesReadThroughModelReplies(String base) {
    return noClasses()
        .that()
        .resideInAPackage(base + "..")
        .should()
        .callMethod(CHAT_RESPONSE, "getResult")
        .as(
            "classes in "
                + base
                + " read a model reply's message through ModelReplies.output, since a reply can"
                + " have no generation")
        .allowEmptyShould(true);
  }

  public static ArchRule toolsBuiltThroughAgentTools(String base) {
    return noClasses()
        .that()
        .resideInAPackage(base + "..")
        .should()
        .dependOnClassesThat()
        .haveFullyQualifiedName(TOOL_CALLBACKS)
        .orShould()
        .dependOnClassesThat()
        .haveFullyQualifiedName(METHOD_TOOL_CALLBACK_PROVIDER)
        .orShould()
        .callMethod(CHAT_CLIENT_REQUEST, "tools", Object[].class.getName())
        .orShould()
        .callMethod(CHAT_CLIENT_BUILDER, "defaultTools", Object[].class.getName())
        .orShould()
        .callMethodWhere(anyOverloadOf(CHAT_CLIENT_REQUEST, "toolCallbacks"))
        .orShould()
        .callMethodWhere(anyOverloadOf(CHAT_CLIENT_BUILDER, "defaultToolCallbacks"))
        .as(
            "classes in "
                + base
                + " build their tools with AgentTools.from and pass them to ChatClient with"
                + " AgentTools.passTo, since Spring AI gives @Tool methods in reflection order and"
                + " removes toolCallbacks in 3.0")
        .allowEmptyShould(true);
  }

  private static DescribedPredicate<JavaMethodCall> anyOverloadOf(String owner, String method) {
    return describe(
        "any overload of " + owner + "." + method,
        call ->
            call.getTargetOwner().getName().equals(owner)
                && call.getTarget().getName().equals(method));
  }

  public static ArchRule toolsAreNotFunctionCallbacks(String base) {
    return noClasses()
        .that()
        .resideInAPackage(base + "..")
        .should()
        .dependOnClassesThat()
        .haveFullyQualifiedName(FUNCTION_TOOL_CALLBACK)
        .as(
            "classes in "
                + base
                + " do not use FunctionToolCallback, which lets a malformed tool call fail the run;"
                + " use a @Tool method built with AgentTools.from, or the platform's"
                + " FinalAnswerCallback")
        .allowEmptyShould(true);
  }

  public static ArchRule testsResideInPackageOfTheirClass(String base) {
    return testClassesShouldResideInTheSamePackageAsImplementation()
        .as("tests in " + base + " reside in the package of their class")
        .allowEmptyShould(true);
  }
}
