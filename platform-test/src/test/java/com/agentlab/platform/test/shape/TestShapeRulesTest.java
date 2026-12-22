package com.agentlab.platform.test.shape;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.importer.ClassFileImporter;

import org.junit.jupiter.api.Test;

class TestShapeRulesTest {

  private static final String FIXTURES = "com.agentlab.fixtures.testshape";

  private final ClassFileImporter importer = new ClassFileImporter();

  @Test
  void shouldFailWhenTestClassDeclaresHelperMethod() {
    // given
    var classes = importer.importPackages(FIXTURES + ".helpermethod");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.testClassesHoldOnlyTests().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("HelperMethodTest.greeting()")
        .hasMessageContaining("1 times");
  }

  @Test
  void shouldFailWhenTestClassDeclaresNestedType() {
    // given
    var classes = importer.importPackages(FIXTURES + ".nestedtype");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.testClassesHoldOnlyTests().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("NestedTypeTest$Reply");
  }

  @Test
  void shouldFailWhenTestDeclaresLocalType() {
    // given
    var classes = importer.importPackages(FIXTURES + ".localtype");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.testClassesHoldOnlyTests().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("Reply");
  }

  @Test
  void shouldPassWhenTestClassHoldsOnlyAllowedMembers() {
    // given
    var classes = importer.importPackages(FIXTURES + ".compliant");

    // when/then
    assertThatCode(() -> TestShapeRules.testClassesHoldOnlyTests().check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenConcreteClassIsSpringBootTest() {
    // given
    var classes = importer.importPackages(FIXTURES + ".springboottest");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.springBootTestOnlyOnAbstractBases().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("ConcreteSpringBootTest");
  }

  @Test
  void shouldPassWhenOnlyAbstractBaseIsSpringBootTest() {
    // given
    var classes = importer.importPackages(FIXTURES + ".compliant");

    // when/then
    assertThatCode(() -> TestShapeRules.springBootTestOnlyOnAbstractBases().check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenTestUsesAnyMatcherThroughBddMockito() {
    // given
    var classes = importer.importPackages(FIXTURES + ".anymatcher");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.noBannedTestApis().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("any()");
  }

  @Test
  void shouldFailWhenTestUsesEqMatcher() {
    // given
    var classes = importer.importPackages(FIXTURES + ".eqmatcher");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.noBannedTestApis().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("eq(");
  }

  @Test
  void shouldFailWhenTestUsesMockitoWhen() {
    // given
    var classes = importer.importPackages(FIXTURES + ".mockitowhen");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.noBannedTestApis().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("Mockito.when(");
  }

  @Test
  void shouldFailWhenTestStubsLeniently() {
    // given
    var classes = importer.importPackages(FIXTURES + ".mockitolenient");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.noBannedTestApis().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("Mockito.lenient(");
  }

  @Test
  void shouldFailWhenTestUsesMockitoVerify() {
    // given
    var classes = importer.importPackages(FIXTURES + ".mockitoverify");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.noBannedTestApis().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("Mockito.verify(");
  }

  @Test
  void shouldFailWhenTestUsesJunitAssertions() {
    // given
    var classes = importer.importPackages(FIXTURES + ".junitassert");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.noBannedTestApis().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("assertEquals");
  }

  @Test
  void shouldFailWhenTestUsesHamcrest() {
    // given
    var classes = importer.importPackages(FIXTURES + ".hamcrest");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.noBannedTestApis().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("org.hamcrest");
  }

  @Test
  void shouldPassWhenTestUsesArgThatAndBddMockito() {
    // given
    var classes = importer.importPackages(FIXTURES + ".compliant");

    // when/then
    assertThatCode(() -> TestShapeRules.noBannedTestApis().check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenFakeSleeps() {
    // given
    var classes = importer.importPackages(FIXTURES + ".sleep");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.noSleeping().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("SleepingFake.slowly()");
  }

  @Test
  void shouldFailWhenTestIsNotNamedShould() {
    // given
    var classes = importer.importPackages(FIXTURES + ".badname");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.testsAreNamedForTheirOutcome().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("testSearch");
  }

  @Test
  void shouldFailWhenNestedClassIsNotNamedForSituationOrConcern() {
    // given
    var classes = importer.importPackages(FIXTURES + ".badnested");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.testsAreNamedForTheirOutcome().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("BadNestedTest$Search");
  }

  @Test
  void shouldPassWhenTestsAndNestedClassesAreNamedByTheStandard() {
    // given
    var classes = importer.importPackages(FIXTURES + ".compliant");

    // when/then
    assertThatCode(() -> TestShapeRules.testsAreNamedForTheirOutcome().check(classes))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldFailWhenOuterClassOfNestedTestsDeclaresHelper() {
    // given
    var classes = importer.importPackages(FIXTURES + ".nestedonly");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.testClassesHoldOnlyTests().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("NestedOnlyTest.greeting()");
  }

  @Test
  void shouldFailWhenClassInheritingTestsDeclaresHelperButNotOnItsOverride() {
    // given
    var classes = importer.importPackages(FIXTURES + ".inherited");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.testClassesHoldOnlyTests().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("InheritedTest.extra()")
        .hasMessageNotContaining("InheritedTest.name()")
        .hasMessageContaining("1 times");
  }

  @Test
  void shouldFailWhenTestVerifiesInOrderWithMockito() {
    // given
    var classes = importer.importPackages(FIXTURES + ".inorder");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.noBannedTestApis().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("InOrder.verify(");
  }

  @Test
  void shouldFailWhenFakeSleepsThroughTimeUnit() {
    // given
    var classes = importer.importPackages(FIXTURES + ".timeunit");

    // when/then
    assertThatThrownBy(() -> TestShapeRules.noSleeping().check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("TimeUnitFake.slowly()");
  }
}
