package com.agentlab.newsdesk.application.label;

import static com.agentlab.newsdesk.test.fixtures.FixtureDays.DIRECTORY;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.NewsdeskIntegrationTest;
import com.agentlab.newsdesk.application.label.LabelCommand.Result;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.FileSystemUtils;

class LabelCommandIntegrationTest extends NewsdeskIntegrationTest {

  private static final String BLANK = "\"\",\"\"\n";

  @TempDir private static Path corpus;

  @Autowired private LabelCommand command;

  @DynamicPropertySource
  static void corpus(DynamicPropertyRegistry registry) {
    registry.add("newsdesk.corpus.directory", () -> corpus);
  }

  @BeforeEach
  void copyFixtureDays() throws IOException {
    FileSystemUtils.deleteRecursively(corpus.resolve("labels"));
    FileSystemUtils.copyRecursively(DIRECTORY, corpus);
  }

  @Test
  void shouldWriteCheckAndCompareTheSheetsOfADay() throws IOException {
    // given
    var first = corpus.resolve("labels/2026-02-24.csv");
    var second = corpus.resolve("labels/2026-02-24.second.csv");
    command.run(List.of("write", "2026-02-24"));
    Files.writeString(first, Files.readString(first).replace(BLANK, "y,market\n"));
    command.run(List.of("write", "2026-02-24", "second"));
    Files.writeString(
        second, Files.readString(second).replaceFirst(BLANK, "n,\n").replace(BLANK, "y,market\n"));

    // when
    var compared = command.run(List.of("compare", "2026-02-24"));

    // then
    assertThat(command.run(List.of("check", "2026-02-24")))
        .isEqualTo(
            new Result(true, List.of("The sheet matches its day and every item is labelled")));
    assertThat(compared.succeeded()).isTrue();
    assertThat(compared.lines())
        .hasSize(4)
        .startsWith(
            "Same mark, all items: 7 of 8 (87.5%)",
            "Same mark, items either sheet marks y: 7 of 8 (87.5%)",
            "Same category, items both sheets mark y: 7 of 7 (100.0%)")
        .last()
        .asString()
        .startsWith("item 1 https://")
        .endsWith(": first y market, second n");
  }

  @Test
  void shouldListTheProblemsOfEitherSheetInsteadOfComparing() throws IOException {
    // given
    var first = corpus.resolve("labels/2026-02-24.csv");
    command.run(List.of("write", "2026-02-24"));
    Files.writeString(first, Files.readString(first).replace(BLANK, "n,\n"));
    command.run(List.of("write", "2026-02-24", "second"));

    // when
    var result = command.run(List.of("compare", "2026-02-24"));

    // then
    assertThat(result.succeeded()).isFalse();
    assertThat(result.lines())
        .hasSize(8)
        .allMatch(
            line -> line.startsWith("second sheet: item") && line.endsWith("is not labelled yet"));
  }

  @Test
  void shouldRefuseAPartialDayAndWriteNothing() {
    // when
    var result = command.run(List.of("write", "2026-03-10"));

    // then
    assertThat(result)
        .isEqualTo(
            new Result(
                false,
                List.of(
                    "The news day 2026-03-10 is not complete: authority MISSED_BETWEEN_CAPTURES,"
                        + " tollgate MISSED_BETWEEN_CAPTURES")));
    assertThat(corpus.resolve("labels/2026-03-10.csv")).doesNotExist();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "write",
        "write today",
        "erase 2026-02-24",
        "write 2026-02-24 third",
        "compare 2026-02-24 second"
      })
  void shouldShowItsUsageForAnythingElse(String arguments) {
    // when
    var result = command.run(List.of(arguments.split(" ", -1)));

    // then
    assertThat(result).isEqualTo(new Result(false, List.of(LabelCommand.USAGE)));
  }
}
