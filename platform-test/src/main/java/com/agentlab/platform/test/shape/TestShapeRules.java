package com.agentlab.platform.test.shape;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static lombok.AccessLevel.PRIVATE;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import lombok.NoArgsConstructor;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.mockito.ArgumentMatchers;
import org.mockito.InOrder;

@NoArgsConstructor(access = PRIVATE)
public final class TestShapeRules {

  private static final List<String> TEST_ANNOTATIONS =
      List.of(
          "org.junit.jupiter.api.Test",
          "org.junit.jupiter.params.ParameterizedTest",
          "org.junit.jupiter.api.RepeatedTest",
          "org.junit.jupiter.api.TestFactory",
          "org.junit.jupiter.api.TestTemplate");

  private static final List<String> OTHER_ALLOWED_METHOD_ANNOTATIONS =
      List.of(
          "org.junit.jupiter.api.BeforeEach",
          "org.junit.jupiter.api.AfterEach",
          "org.junit.jupiter.api.BeforeAll",
          "org.junit.jupiter.api.AfterAll",
          "org.springframework.context.annotation.Bean",
          "org.springframework.test.context.DynamicPropertySource");

  private static final String NESTED = "org.junit.jupiter.api.Nested";
  private static final String TEST_CONFIGURATION =
      "org.springframework.boot.test.context.TestConfiguration";
  private static final String SPRING_BOOT_TEST =
      "org.springframework.boot.test.context.SpringBootTest";
  private static final String METHOD_SOURCE = "org.junit.jupiter.params.provider.MethodSource";
  private static final String MOCKITO = "org.mockito.Mockito";
  private static final Set<String> GENERIC_MATCHERS =
      Arrays.stream(ArgumentMatchers.class.getDeclaredMethods())
          .filter(method -> Modifier.isPublic(method.getModifiers()))
          .map(Method::getName)
          .filter(name -> !name.endsWith("That") && !name.equals("assertArg"))
          .collect(Collectors.toUnmodifiableSet());

  public static ArchRule testClassesHoldOnlyTests() {
    return CompositeArchRule.of(
            methods()
                .that(areDeclaredInATestClass())
                .and(areWrittenInSource())
                .should(beTestsLifecycleOrWiring()))
        .and(classes().that(areDeclaredInsideATestClass()).should(beNestedOrTestConfiguration()))
        .as(
            "test classes declare only tests, lifecycle, @Bean and @DynamicPropertySource methods,"
                + " @MethodSource providers, overrides of inherited methods, and @Nested or"
                + " @TestConfiguration classes")
        .allowEmptyShould(true);
  }

  public static ArchRule springBootTestOnlyOnAbstractBases() {
    return classes()
        .that()
        .areMetaAnnotatedWith(SPRING_BOOT_TEST)
        .should()
        .haveModifier(JavaModifier.ABSTRACT)
        .as("@SpringBootTest is only on abstract base classes")
        .allowEmptyShould(true);
  }

  public static ArchRule noBannedTestApis() {
    return CompositeArchRule.of(
            noClasses()
                .should()
                .callMethodWhere(isGenericArgumentMatcher())
                .as("tests use no generic Mockito argument matchers (any…, eq and the rest)"))
        .and(
            noClasses()
                .should()
                .callMethodWhere(isMockitoStubOrVerify())
                .as("tests stub and verify with BDDMockito, not Mockito.when, lenient or verify"))
        .and(
            noClasses()
                .should()
                .dependOnClassesThat()
                .haveFullyQualifiedName("org.junit.jupiter.api.Assertions")
                .orShould()
                .dependOnClassesThat()
                .haveFullyQualifiedName("org.junit.Assert")
                .orShould()
                .dependOnClassesThat()
                .resideInAPackage("org.hamcrest..")
                .as("tests assert with AssertJ, not JUnit assertions or Hamcrest"))
        .allowEmptyShould(true);
  }

  public static ArchRule noSleeping() {
    return noClasses()
        .should()
        .callMethodWhere(
            DescribedPredicate.describe(
                "Thread.sleep",
                (JavaMethodCall call) ->
                    (call.getTargetOwner().isEquivalentTo(Thread.class)
                            || call.getTargetOwner().isAssignableTo(TimeUnit.class))
                        && call.getName().equals("sleep")))
        .as("tests and fixtures never call Thread.sleep; block on a latch or use Awaitility")
        .allowEmptyShould(true);
  }

  public static ArchRule testsAreNamedForTheirOutcome() {
    return CompositeArchRule.of(
            methods()
                .that(areTests())
                .should()
                .haveNameMatching("should[A-Z][A-Za-z0-9]*")
                .as("tests are named should{Outcome}[When{Condition}]"))
        .and(
            classes()
                .that()
                .areAnnotatedWith(NESTED)
                .should()
                .haveNameMatching(".*\\$(When[A-Z][A-Za-z0-9]*|[A-Za-z0-9]+Tests)")
                .as("@Nested classes are named When{Situation} or {Concern}Tests"))
        .allowEmptyShould(true);
  }

  static boolean isTestClass(JavaClass javaClass) {
    if (javaClass.getModifiers().contains(JavaModifier.ABSTRACT)) {
      return false;
    }
    return javaClass.isAnnotatedWith(NESTED)
        || declaresTests(javaClass)
        || javaClass.getAllRawSuperclasses().stream().anyMatch(TestShapeRules::declaresTests)
        || nestedTestClassesOf(javaClass).findAny().isPresent();
  }

  private static boolean declaresTests(JavaClass javaClass) {
    return javaClass.getMethods().stream().anyMatch(TestShapeRules::isTest);
  }

  private static Stream<JavaClass> nestedTestClassesOf(JavaClass javaClass) {
    return javaClass.getDirectDependenciesToSelf().stream()
        .map(Dependency::getOriginClass)
        .filter(origin -> origin.isAnnotatedWith(NESTED))
        .filter(origin -> origin.getEnclosingClass().filter(javaClass::equals).isPresent())
        .distinct();
  }

  private static boolean overridesInheritedMethod(JavaMethod method) {
    var owner = method.getOwner();
    return Stream.concat(
            owner.getAllRawSuperclasses().stream(), owner.getAllRawInterfaces().stream())
        .flatMap(type -> type.getMethods().stream())
        .anyMatch(inherited ->
            inherited.getName().equals(method.getName())
                && inherited.getRawParameterTypes().equals(method.getRawParameterTypes()));
  }

  private static boolean isTest(JavaMethod method) {
    return TEST_ANNOTATIONS.stream().anyMatch(method::isAnnotatedWith);
  }

  private static DescribedPredicate<JavaMethod> areTests() {
    return DescribedPredicate.describe("are tests", TestShapeRules::isTest);
  }

  private static DescribedPredicate<JavaMethod> areDeclaredInATestClass() {
    return DescribedPredicate.describe(
        "are declared in a test class", method -> isTestClass(method.getOwner()));
  }

  private static DescribedPredicate<JavaMethod> areWrittenInSource() {
    return DescribedPredicate.describe(
        "are written in source",
        method ->
            !method.getModifiers().contains(JavaModifier.SYNTHETIC)
                && !method.getName().startsWith("lambda$"));
  }

  private static ArchCondition<JavaMethod> beTestsLifecycleOrWiring() {
    return new ArchCondition<>(
        "be tests, lifecycle or wiring methods, or @MethodSource providers") {
      @Override
      public void check(JavaMethod method, ConditionEvents events) {
        var allowed =
            isTest(method)
                || OTHER_ALLOWED_METHOD_ANNOTATIONS.stream().anyMatch(method::isAnnotatedWith)
                || isMethodSourceProvider(method)
                || overridesInheritedMethod(method);
        if (!allowed) {
          events.add(
              SimpleConditionEvent.violated(
                  method,
                  "Method <"
                      + method.getFullName()
                      + "> is not a test: move it to a fixture or a base class "
                      + method.getSourceCodeLocation()));
        }
      }
    };
  }

  private static boolean isMethodSourceProvider(JavaMethod method) {
    if (!method.getModifiers().contains(JavaModifier.STATIC)) {
      return false;
    }
    var owner = method.getOwner();
    return Stream.concat(Stream.of(owner), nestedTestClassesOf(owner))
        .flatMap(javaClass -> javaClass.getMethods().stream())
        .flatMap(TestShapeRules::methodSourceNames)
        .anyMatch(name ->
            name.equals(method.getName()) || name.equals(owner.getName() + "#" + method.getName()));
  }

  private static Stream<String> methodSourceNames(JavaMethod test) {
    return test.tryGetAnnotationOfType(METHOD_SOURCE).stream()
        .flatMap(annotation -> {
          var names = methodSourceValues(annotation);
          return names.isEmpty() ? Stream.of(test.getName()) : names.stream();
        })
        .map(name -> name.replaceAll("\\(.*\\)$", ""));
  }

  private static List<String> methodSourceValues(JavaAnnotation<JavaMethod> annotation) {
    return annotation
        .get("value")
        .filter(String[].class::isInstance)
        .map(value -> Arrays.stream((String[]) value).filter(name -> !name.isBlank()).toList())
        .orElse(List.of());
  }

  private static DescribedPredicate<JavaClass> areDeclaredInsideATestClass() {
    return DescribedPredicate.describe(
        "are declared inside a test class",
        javaClass ->
            !javaClass.isAnonymousClass()
                && !javaClass.getModifiers().contains(JavaModifier.SYNTHETIC)
                && javaClass.getEnclosingClass().map(TestShapeRules::isTestClass).orElse(false));
  }

  private static ArchCondition<JavaClass> beNestedOrTestConfiguration() {
    return new ArchCondition<>("be @Nested or @TestConfiguration classes") {
      @Override
      public void check(JavaClass javaClass, ConditionEvents events) {
        if (!javaClass.isAnnotatedWith(NESTED)
            && !javaClass.isMetaAnnotatedWith(TEST_CONFIGURATION)) {
          events.add(
              SimpleConditionEvent.violated(
                  javaClass,
                  "Type <"
                      + javaClass.getName()
                      + "> is declared in a test class: move it to a fixture "
                      + javaClass.getSourceCodeLocation()));
        }
      }
    };
  }

  private static DescribedPredicate<JavaMethodCall> isGenericArgumentMatcher() {
    return DescribedPredicate.describe(
        "a generic argument matcher",
        call ->
            call.getTargetOwner().isAssignableTo(ArgumentMatchers.class)
                && GENERIC_MATCHERS.contains(call.getName()));
  }

  private static DescribedPredicate<JavaMethodCall> isMockitoStubOrVerify() {
    return DescribedPredicate.describe(
        "Mockito.when, Mockito.lenient, Mockito.verify… or InOrder.verify…",
        call ->
            (call.getTargetOwner().isAssignableTo(MOCKITO)
                    && (Set.of("when", "lenient").contains(call.getName())
                        || call.getName().startsWith("verify")))
                || (call.getTargetOwner().isAssignableTo(InOrder.class)
                    && call.getName().startsWith("verify")));
  }
}
