package com.agentlab.platform.test.shape;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.ArchConfiguration;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.library.freeze.FreezingArchRule;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FrozenTestShapeTest {

  private static final String FIXTURES = "com.agentlab.fixtures.testshape";

  private final ClassFileImporter importer = new ClassFileImporter();

  private static final String MODULE_STORE = "archunit.freeze.store.default.path";

  private final String moduleStore = System.getProperty(MODULE_STORE);

  @TempDir private Path store;

  @BeforeEach
  void useTemporaryStore() {
    System.clearProperty(MODULE_STORE);
    ArchConfiguration.get().reset();
    ArchConfiguration.get().setProperty("freeze.store.default.path", store.toString());
    ArchConfiguration.get().setProperty("freeze.store.default.allowStoreCreation", "true");
  }

  @AfterEach
  void restoreModuleStore() {
    if (moduleStore != null) {
      System.setProperty(MODULE_STORE, moduleStore);
    }
    ArchConfiguration.get().reset();
  }

  @Test
  void shouldFailOnlyOnNewViolationWhenHelpersAreFrozen() {
    // given
    FreezingArchRule.freeze(TestShapeRules.testClassesHoldOnlyTests())
        .check(importer.importPackages(FIXTURES + ".helpermethod"));
    var classes = importer.importPackages(FIXTURES + ".helpermethod", FIXTURES + ".nestedtype");

    // when/then
    assertThatThrownBy(
            () -> FreezingArchRule.freeze(TestShapeRules.testClassesHoldOnlyTests()).check(classes))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining("NestedTypeTest$Reply")
        .hasMessageNotContaining("greeting");
  }

  @Test
  void shouldDropFixedViolationFromStore() throws Exception {
    // given
    FreezingArchRule.freeze(TestShapeRules.testClassesHoldOnlyTests())
        .check(importer.importPackages(FIXTURES + ".helpermethod"));
    var fixed = importer.importPackages(FIXTURES + ".compliant");

    // when
    FreezingArchRule.freeze(TestShapeRules.testClassesHoldOnlyTests()).check(fixed);

    // then
    try (var files = Files.walk(store)) {
      assertThat(files.filter(Files::isRegularFile).toList())
          .hasSizeGreaterThan(1)
          .allSatisfy(file -> assertThat(file).content().doesNotContain("greeting"));
    }
  }
}
