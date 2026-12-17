package com.agentlab.platform.test.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackages;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;
import static lombok.AccessLevel.PRIVATE;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * The architecture rules every agent module is held to: the hexagonal rules of the Architecture
 * Standards §2, ported as written, and AG-H1. Each rule takes the module's base package, such as
 * {@code com.agentlab.research}, and passes on a module with no classes yet.
 */
@NoArgsConstructor(access = PRIVATE)
public final class AgentArchitectureRules {

  /** platform-core's Spring-free run package, the only part of the platform the domain may use. */
  public static final String RUN_PACKAGE = "com.agentlab.platform.run";

  private static final String PLATFORM_PACKAGE = "com.agentlab.platform";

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

  /** Every rule an agent module runs, in one list. */
  public static List<ArchRule> agentRules(String base) {
    return List.of(
        layersRespectDependencyDirection(base),
        domainIsFrameworkFree(base),
        domainUsesSpringOnlyForWiringAndTransactions(base),
        noSpringAiOrProviderSdkInDomainOrApplication(base),
        domainUsesOnlyTheRunPackageOfThePlatform(base),
        entitiesStayInPersistenceAdapters(base),
        controllersStayInApplication(base),
        adaptersImplementDomainPorts(base),
        generalCodingRules(base));
  }

  /** Domain depends on no layer; application and infrastructure never on each other. */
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
            base + ".application.controller..",
            base + ".application.stream..",
            base + ".application.job..",
            base + ".application.security..")
        .layer("DOMAIN")
        .definedBy(base + ".domain..")
        .layer("INFRASTRUCTURE")
        .definedBy(base + ".infrastructure..")
        .whereLayer("CONTRACTS")
        .mayNotAccessAnyLayer()
        .whereLayer("DOMAIN")
        .mayNotAccessAnyLayer()
        .whereLayer("APPLICATION")
        .mayOnlyAccessLayers("CONTRACTS", "CONFIG", "DOMAIN")
        .whereLayer("INFRASTRUCTURE")
        .mayOnlyAccessLayers("CONTRACTS", "CONFIG", "DOMAIN")
        .allowEmptyShould(true);
  }

  /** The domain never depends on persistence, web, messaging, HTTP-client or JSON types. */
  public static ArchRule domainIsFrameworkFree(String base) {
    return noClasses()
        .that()
        .resideInAPackage(base + ".domain..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(FRAMEWORKS_OUTSIDE_THE_DOMAIN)
        .allowEmptyShould(true);
  }

  /** The domain uses Spring only for stereotypes and transactions. */
  public static ArchRule domainUsesSpringOnlyForWiringAndTransactions(String base) {
    return noClasses()
        .that()
        .resideInAPackage(base + ".domain..")
        .should()
        .dependOnClassesThat(
            resideInAPackage("org.springframework..")
                .and(
                    resideOutsideOfPackages(
                        "org.springframework.stereotype..", "org.springframework.transaction..")))
        .allowEmptyShould(true);
  }

  /** AG-H1: domain and application code never touch Spring AI or a provider SDK. */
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

  /** AG-H1: of the platform, the domain uses only the Spring-free run package. */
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

  /** AG-H1: the run package stays plain Java, free of Spring and Spring AI. */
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

  /** Standard streams, java.util.logging, field injection and generic exceptions. */
  public static ArchRule generalCodingRules(String base) {
    return CompositeArchRule.of(NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS)
        .and(NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING)
        .and(NO_CLASSES_SHOULD_USE_FIELD_INJECTION)
        .and(NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS)
        .as("production classes in " + base + " follow the general coding rules")
        .allowEmptyShould(true);
  }
}
