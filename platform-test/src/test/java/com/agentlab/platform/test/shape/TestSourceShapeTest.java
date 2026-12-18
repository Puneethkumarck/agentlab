package com.agentlab.platform.test.shape;

import static com.agentlab.platform.test.shape.TestShapeFixtures.sourceFixture;
import static com.agentlab.platform.test.shape.TestShapeFixtures.sourceFixtureText;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TestSourceShapeTest {

  @Test
  void shouldReportTestWithoutMarkers() {
    // given
    var source = sourceFixtureText("NoMarkers.java.txt");

    // when
    var violations = TestSourceShape.violations("NoMarkersTest.java", source);

    // then
    assertThat(violations)
        .containsExactly(
            "NoMarkersTest.java:6 shouldAnswer: needs // when and // then, or // when/then");
  }

  @Test
  void shouldReportTwoStatementsUnderWhen() {
    // given
    var source = sourceFixtureText("TwoStatementsUnderWhen.java.txt");

    // when
    var violations = TestSourceShape.violations("TwoStatementsUnderWhenTest.java", source);

    // then
    assertThat(violations)
        .containsExactly(
            "TwoStatementsUnderWhenTest.java:10 shouldAnswerTwice: // when holds 2 statements,"
                + " not one");
  }

  @Test
  void shouldReportExceptionAssertedUnderThen() {
    // given
    var source = sourceFixtureText("ThrownUnderThen.java.txt");

    // when
    var violations = TestSourceShape.violations("ThrownUnderThenTest.java", source);

    // then
    assertThat(violations)
        .containsExactly(
            "ThrownUnderThenTest.java:12 shouldRejectBlankQuestion: assertThatThrownBy belongs"
                + " under // when/then");
  }

  @Test
  void shouldPassCompliantTests() {
    // given
    var source = sourceFixtureText("Compliant.java.txt");

    // when
    var violations = TestSourceShape.violations("CompliantTest.java", source);

    // then
    assertThat(violations).isEmpty();
  }

  @Test
  void shouldReadEverySourceUnderRootsButRuleFixtures(@TempDir Path root) throws Exception {
    // given
    var tests = Files.createDirectories(root.resolve("com/agentlab/research"));
    Files.copy(sourceFixture("NoMarkers.java.txt"), tests.resolve("NoMarkersTest.java"));
    var ruleFixtures = Files.createDirectories(root.resolve("com/agentlab/fixtures/testshape"));
    Files.copy(sourceFixture("NoMarkers.java.txt"), ruleFixtures.resolve("IgnoredTest.java"));

    // when
    var violations = TestSourceShape.violations(List.of(root, root.resolve("absent")));

    // then
    assertThat(violations)
        .singleElement()
        .asString()
        .startsWith("com/agentlab/research/NoMarkersTest.java:6 shouldAnswer");
  }

  @Test
  void shouldReportExceptionAssertedUnderThenAfterEarlierWhenThen() {
    // given
    var source = sourceFixtureText("ThrownAfterThen.java.txt");

    // when
    var violations = TestSourceShape.violations("ThrownAfterThenTest.java", source);

    // then
    assertThat(violations)
        .containsExactly(
            "ThrownAfterThenTest.java:14 shouldRejectTwice: assertThatThrownBy belongs under"
                + " // when/then");
  }

  @Test
  void shouldReportWhenThenWithoutExceptionAssertion() {
    // given
    var source = sourceFixtureText("WhenThenWithoutException.java.txt");

    // when
    var violations = TestSourceShape.violations("WhenThenWithoutExceptionTest.java", source);

    // then
    assertThat(violations)
        .containsExactly(
            "WhenThenWithoutExceptionTest.java:7 shouldAnswer: // when/then is for exception"
                + " tests; use // when and // then",
            "WhenThenWithoutExceptionTest.java:13 shouldFailRule: // when/then is for exception"
                + " tests; use // when and // then",
            "WhenThenWithoutExceptionTest.java:19 shouldPassEveryRule: // when/then is for"
                + " exception tests; use // when and // then",
            "WhenThenWithoutExceptionTest.java:25 shouldFailThenAnswer: // when/then holds an"
                + " action after its exception assertion",
            "WhenThenWithoutExceptionTest.java:32 shouldPrepareBeforeAsserting: // when/then is"
                + " for exception tests; use // when and // then");
  }
}
