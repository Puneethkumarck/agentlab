package com.agentlab.platform.test.shape;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.library.freeze.FreezingArchRule;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class TestShapeTest {

  public static final String TEST_CLASSES_PROPERTY = "agentlab.testShape.testClasses";
  public static final String FIXTURE_CLASSES_PROPERTY = "agentlab.testShape.fixtureClasses";
  public static final String TEST_SOURCES_PROPERTY = "agentlab.testShape.testSources";

  private static final Pattern RULE_FIXTURES = Pattern.compile(".*/com/agentlab/fixtures/.*");

  private static final Pattern TEST_SOURCE_SET_CLASSES =
      Pattern.compile(".*/build/classes/java/(test|integrationTest|businessTest)/.*");

  private static final Pattern TEST_FIXTURE_CLASSES =
      Pattern.compile(".*/build/classes/java/testFixtures/.*|.*-test-fixtures\\.jar.*");

  public static final ImportOption TEST_SOURCE_SETS =
      location -> location.matches(TEST_SOURCE_SET_CLASSES) && !location.matches(RULE_FIXTURES);

  public static final ImportOption TEST_FIXTURES =
      location -> location.matches(TEST_FIXTURE_CLASSES) && !location.matches(RULE_FIXTURES);

  private JavaClasses testClasses;
  private JavaClasses testAndFixtureClasses;

  @Test
  void shouldHoldOnlyTestsInTestClasses() {
    FreezingArchRule.freeze(TestShapeRules.testClassesHoldOnlyTests()).check(testClasses());
  }

  @Test
  void shouldPutSpringBootTestOnlyOnAbstractBases() {
    TestShapeRules.springBootTestOnlyOnAbstractBases().check(testAndFixtureClasses());
  }

  @Test
  void shouldUseNoBannedTestApis() {
    TestShapeRules.noBannedTestApis().check(testAndFixtureClasses());
  }

  @Test
  void shouldNeverSleep() {
    TestShapeRules.noSleeping().check(testAndFixtureClasses());
  }

  @Test
  void shouldNameTestsForTheirOutcome() {
    TestShapeRules.testsAreNamedForTheirOutcome().check(testClasses());
  }

  @Test
  void shouldMarkGivenWhenThen() {
    assertThat(TestSourceShape.violations(paths(TEST_SOURCES_PROPERTY)))
        .as("tests without the given/when/then shape of the Testing Standards")
        .isEmpty();
  }

  private JavaClasses testClasses() {
    if (testClasses == null) {
      testClasses =
          new ClassFileImporter()
              .withImportOption(TEST_SOURCE_SETS)
              .importPaths(paths(TEST_CLASSES_PROPERTY));
    }
    return testClasses;
  }

  private JavaClasses testAndFixtureClasses() {
    if (testAndFixtureClasses == null) {
      testAndFixtureClasses =
          new ClassFileImporter()
              .withImportOption(location ->
                  TEST_SOURCE_SETS.includes(location) || TEST_FIXTURES.includes(location))
              .importPaths(concat(paths(TEST_CLASSES_PROPERTY), paths(FIXTURE_CLASSES_PROPERTY)));
    }
    return testAndFixtureClasses;
  }

  private static List<Path> concat(List<Path> first, List<Path> second) {
    return Stream.concat(first.stream(), second.stream()).toList();
  }

  private static List<Path> paths(String property) {
    var value = System.getProperty(property);
    assertThat(value)
        .as("system property %s, which the build sets on every test task", property)
        .isNotNull();
    return Arrays.stream(value.split(File.pathSeparator))
        .filter(path -> !path.isBlank())
        .map(Path::of)
        .filter(Files::exists)
        .toList();
  }
}
