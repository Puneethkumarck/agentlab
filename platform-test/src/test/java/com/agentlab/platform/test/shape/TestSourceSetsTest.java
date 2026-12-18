package com.agentlab.platform.test.shape;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.importer.Location;

import java.nio.file.Path;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TestSourceSetsTest {

  @ParameterizedTest
  @ValueSource(strings = {"test", "integrationTest", "businessTest"})
  void shouldIncludeEveryTestSourceSet(String sourceSet) {
    // given
    var location = Location.of(Path.of("/repo/build/classes/java/" + sourceSet + "/a/BTest.class"));

    // when
    var included = TestShapeTest.TEST_SOURCE_SETS.includes(location);

    // then
    assertThat(included).isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "/repo/build/classes/java/main/a/B.class",
        "/repo/build/classes/java/testFixtures/a/BFixtures.class",
        "/repo/build/classes/java/test/com/agentlab/fixtures/testshape/a/BTest.class"
      })
  void shouldLeaveOutProductionFixturesAndRuleFixtures(String path) {
    // given
    var location = Location.of(Path.of(path));

    // when
    var included = TestShapeTest.TEST_SOURCE_SETS.includes(location);

    // then
    assertThat(included).isFalse();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "/repo/build/classes/java/testFixtures/a/BFixtures.class",
        "/repo/build/classes/java/testFixtures/b/c/DFixtures.class"
      })
  void shouldIncludeTestFixtures(String path) {
    // given
    var location = Location.of(Path.of(path));

    // when
    var included = TestShapeTest.TEST_FIXTURES.includes(location);

    // then
    assertThat(included).isTrue();
  }
}
