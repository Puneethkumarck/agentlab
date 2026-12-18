package com.agentlab.platform.test.shape;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TestSourceShapeTest {

  private static final String FIXTURES = "/testshape/";

  @Test
  void shouldReportTestWithoutMarkers() throws Exception {
    // given
    var source =
        Files.readString(
            Path.of(
                Objects.requireNonNull(getClass().getResource(FIXTURES + "NoMarkers.java.txt"))
                    .toURI()));

    // when
    var violations = TestSourceShape.violations("NoMarkersTest.java", source);

    // then
    assertThat(violations)
        .containsExactly(
            "NoMarkersTest.java:6 shouldAnswer: needs // when and // then, or // when/then");
  }

  @Test
  void shouldReportTwoStatementsUnderWhen() throws Exception {
    // given
    var source =
        Files.readString(
            Path.of(
                Objects.requireNonNull(
                        getClass().getResource(FIXTURES + "TwoStatementsUnderWhen.java.txt"))
                    .toURI()));

    // when
    var violations = TestSourceShape.violations("TwoStatementsUnderWhenTest.java", source);

    // then
    assertThat(violations)
        .containsExactly(
            "TwoStatementsUnderWhenTest.java:10 shouldAnswerTwice: // when holds 2 statements,"
                + " not one");
  }

  @Test
  void shouldReportExceptionAssertedUnderThen() throws Exception {
    // given
    var source =
        Files.readString(
            Path.of(
                Objects.requireNonNull(
                        getClass().getResource(FIXTURES + "ThrownUnderThen.java.txt"))
                    .toURI()));

    // when
    var violations = TestSourceShape.violations("ThrownUnderThenTest.java", source);

    // then
    assertThat(violations)
        .containsExactly(
            "ThrownUnderThenTest.java:12 shouldRejectBlankQuestion: assertThatThrownBy belongs"
                + " under // when/then");
  }

  @Test
  void shouldPassCompliantTests() throws Exception {
    // given
    var source =
        Files.readString(
            Path.of(
                Objects.requireNonNull(getClass().getResource(FIXTURES + "Compliant.java.txt"))
                    .toURI()));

    // when
    var violations = TestSourceShape.violations("CompliantTest.java", source);

    // then
    assertThat(violations).isEmpty();
  }

  @Test
  void shouldReadEverySourceUnderRootsButRuleFixtures(@TempDir Path root) throws Exception {
    // given
    var tests = Files.createDirectories(root.resolve("com/agentlab/research"));
    Files.copy(
        Path.of(
            Objects.requireNonNull(getClass().getResource(FIXTURES + "NoMarkers.java.txt"))
                .toURI()),
        tests.resolve("NoMarkersTest.java"));
    var ruleFixtures = Files.createDirectories(root.resolve("com/agentlab/fixtures/testshape"));
    Files.copy(
        Path.of(
            Objects.requireNonNull(getClass().getResource(FIXTURES + "NoMarkers.java.txt"))
                .toURI()),
        ruleFixtures.resolve("IgnoredTest.java"));

    // when
    var violations = TestSourceShape.violations(List.of(root, root.resolve("absent")));

    // then
    assertThat(violations)
        .singleElement()
        .asString()
        .startsWith("com/agentlab/research/NoMarkersTest.java:6 shouldAnswer");
  }
}
