package com.agentlab.regulation.test.eval;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OwnCodeTest {

  private static final Path MAIN = Path.of("src/main");

  private static final Predicate<JavaClass> USES_LANGGRAPH4J =
      using ->
          using.getDirectDependenciesFromSelf().stream()
              .anyMatch(
                  used -> used.getTargetClass().getPackageName().startsWith("org.bsc.langgraph4j"));

  @TempDir private Path directory;

  @Test
  void shouldLeaveOutBlankLinesAndImports() throws IOException {
    // given
    var file = directory.resolve("Bell.java");
    Files.writeString(
        file,
        """
        package com.agentlab;

        import java.util.List;
        import static java.util.List.of;

        record Bell(List<String> tones) {
          \s
        }
        """);

    // when
    var lines = OwnCode.lines(file);

    // then
    assertThat(lines).isEqualTo(2);
  }

  @Test
  void shouldNameOnlyFilesThatExistAndEachOnce() {
    // when
    var files = Arrays.stream(OwnCode.values()).flatMap(code -> code.files(MAIN).stream()).toList();

    // then
    assertThat(files).doesNotHaveDuplicates().allSatisfy(file -> assertThat(file).isRegularFile());
  }

  @Test
  void shouldNameEveryFileThatUsesTheLibraryOfLanggraph() {
    // given
    var classes = new ClassFileImporter().importPath("build/classes/java/main");

    // when
    var files = Arrays.stream(OwnCode.values()).flatMap(code -> code.files(MAIN).stream()).toList();

    // then
    assertThat(classes.that(DescribedPredicate.describe("use LangGraph4j", USES_LANGGRAPH4J)))
        .isNotEmpty()
        .extracting(using -> using.getName().replaceFirst("\\$.*", "").replace('.', '/'))
        .extracting(name -> MAIN.resolve("java/" + name + ".java"))
        .allSatisfy(file -> assertThat(files).contains(file));
  }

  @Test
  void shouldShowTheLoopApartFromSavingRuns() {
    // when
    var table = OwnCode.table(MAIN);

    // then
    assertThat(table)
        .containsSubsequence(
            "| graph | its loop | 1 |",
            "| langgraph | its loop | 3 |",
            "| langgraph | saving, resuming, branching and deleting runs |");
  }
}
