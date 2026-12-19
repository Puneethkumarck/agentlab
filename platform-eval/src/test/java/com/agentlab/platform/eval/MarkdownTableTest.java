package com.agentlab.platform.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MarkdownTableTest {

  private static final MarkdownTable TABLE = new MarkdownTable(List.of("Variant", "Passes"));

  @TempDir Path dir;

  @Test
  void shouldReplaceTheRowWithTheSameKeyAndKeepTheTextAround() throws IOException {
    // given
    var file =
        Files.writeString(
            dir.resolve("results.md"),
            """
            # Results

            | Variant | Passes |
            |---|---|
            | baseline | 5/7 |
            | chain | 6/7 |

            The end.
            """);

    // when
    TABLE.write(file, List.of("baseline", "7/7"), 1);

    // then
    assertThat(Files.readString(file))
        .isEqualTo(
            """
            # Results

            | Variant | Passes |
            |---|---|
            | baseline | 7/7 |
            | chain | 6/7 |

            The end.
            """);
  }

  @Test
  void shouldKeepASecondTableApartFromTheFirst() throws IOException {
    // given
    var file = Files.writeString(dir.resolve("results.md"), "| Day |\n|---|\n| one |\n");

    // when
    TABLE.write(file, List.of("baseline", "7/7"), 1);

    // then
    assertThat(Files.readString(file))
        .isEqualTo(
            """
            | Day |
            |---|
            | one |

            | Variant | Passes |
            |---|---|
            | baseline | 7/7 |
            """);
  }

  @Test
  void shouldRefuseARowOfAnotherWidth() {
    // when/then
    assertThatThrownBy(() -> TABLE.write(dir.resolve("results.md"), List.of("baseline"), 1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("A row of 1 cells in a table of 2 columns");
  }
}
