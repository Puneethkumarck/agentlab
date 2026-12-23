package com.agentlab.regulation.test.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OwnCodeTest {

  private static final Path MAIN = Path.of("src/main");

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
  void shouldNameEveryFileThatUsesTheLibraryOfLanggraph() throws IOException {
    // given
    var named = Arrays.stream(OwnCode.values()).flatMap(code -> code.files(MAIN).stream()).toList();

    // when
    try (var files = Files.walk(MAIN.resolve("java"))) {
      var using =
          files
              .filter(Files::isRegularFile)
              .filter(file -> {
                try {
                  return Files.readString(file).contains("org.bsc.langgraph4j");
                } catch (IOException failure) {
                  throw new UncheckedIOException(failure);
                }
              })
              .toList();

      // then
      assertThat(using).isNotEmpty().allSatisfy(file -> assertThat(named).contains(file));
    }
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
