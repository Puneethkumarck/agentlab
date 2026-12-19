package com.agentlab.newsdesk.application.label;

import static com.agentlab.newsdesk.test.fixtures.FixtureDays.DIRECTORY;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.sheetOf;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.NewsdeskIntegrationTest;
import com.agentlab.newsdesk.application.label.LabelCommand.Result;
import com.agentlab.newsdesk.domain.label.LabelPass;
import com.agentlab.newsdesk.domain.label.LabelRow;
import com.agentlab.newsdesk.domain.label.LabelSheetRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.FileSystemUtils;

class LabelCommandIntegrationTest extends NewsdeskIntegrationTest {

  private static final String BLANK = "\"\",\"\"\n";

  @TempDir private static Path corpus;

  @Autowired private LabelCommand command;
  @Autowired private LabelSheetRepository sheets;

  private Path first;
  private Path second;

  @DynamicPropertySource
  static void corpus(DynamicPropertyRegistry registry) {
    registry.add("newsdesk.corpus.directory", () -> corpus);
  }

  @BeforeEach
  void copyFixtureDays() throws IOException {
    FileSystemUtils.deleteRecursively(corpus.resolve("labels"));
    FileSystemUtils.copyRecursively(DIRECTORY.resolve("captures"), corpus.resolve("captures"));
    var labels = Files.createDirectories(corpus.resolve("labels"));
    first = labels.resolve("2026-02-24.csv");
    second = labels.resolve("2026-02-24.second.csv");
  }

  @Test
  void shouldListEveryItemOfTheDayInOrderWithBlankLabels() {
    // when
    var result = command.run(List.of("write", "2026-02-10"));

    // then
    assertThat(result)
        .isEqualTo(new Result(true, List.of("Wrote " + corpus.resolve("labels/2026-02-10.csv"))));
    assertThat(sheets.find(LocalDate.parse("2026-02-10"), LabelPass.FIRST))
        .contains(
            sheetOf(
                new LabelRow("https://settlements.example/wallet-recovery", "", ""),
                new LabelRow("https://bankoffice.example/2026-12.html", "", ""),
                new LabelRow("https://ledger.example/corvid-licence", "", ""),
                new LabelRow("https://tollgate.example/orrin-cross-border", "", ""),
                new LabelRow("https://ledger.example/miners-summit", "", ""),
                new LabelRow("https://tollgate.example/quillpay-agents", "", ""),
                new LabelRow("https://authority.example/token-custody-answers", "", ""),
                new LabelRow("https://bankoffice.example/2026-13.html", "", ""),
                new LabelRow("https://ledger.example/fernbank-payroll", "", ""),
                new LabelRow("https://tollgate.example/mapletree-palm", "", "")));
  }

  @Test
  void shouldPassAFilledSheet() throws IOException {
    // given
    command.run(List.of("write", "2026-02-24"));
    Files.writeString(first, Files.readString(first).replace(BLANK, "y,none\n"));

    // when
    var result = command.run(List.of("check", "2026-02-24"));

    // then
    assertThat(result)
        .isEqualTo(
            new Result(true, List.of("The sheet matches its day and every item is labelled")));
  }

  @Test
  void shouldCompareTheTwoSheetsOfADay() throws IOException {
    // given
    command.run(List.of("write", "2026-02-24"));
    Files.writeString(first, Files.readString(first).replace(BLANK, "y,market\n"));
    command.run(List.of("write", "2026-02-24", "second"));
    Files.writeString(
        second, Files.readString(second).replaceFirst(BLANK, "n,\n").replace(BLANK, "y,market\n"));

    // when
    var result = command.run(List.of("compare", "2026-02-24"));

    // then
    assertThat(result)
        .isEqualTo(
            new Result(
                true,
                List.of(
                    "Same mark, all items: 7 of 8 (87.5%)",
                    "Same mark, items either sheet marks y: 7 of 8 (87.5%)",
                    "Same category, items both sheets mark y: 7 of 7 (100.0%)",
                    "item 1 https://settlements.example/larkspur-decision: first y market,"
                        + " second n")));
  }

  @Test
  void shouldShowSharesOverNoItemsAsNotApplicable() throws IOException {
    // given
    command.run(List.of("write", "2026-02-24"));
    Files.writeString(first, Files.readString(first).replace(BLANK, "n,\n"));
    command.run(List.of("write", "2026-02-24", "second"));
    Files.writeString(second, Files.readString(second).replace(BLANK, "n,\n"));

    // when
    var result = command.run(List.of("compare", "2026-02-24"));

    // then
    assertThat(result)
        .isEqualTo(
            new Result(
                true,
                List.of(
                    "Same mark, all items: 8 of 8 (100.0%)",
                    "Same mark, items either sheet marks y: not applicable, no items",
                    "Same category, items both sheets mark y: not applicable, no items")));
  }

  @Test
  void shouldListTheProblemsOfEitherSheetInsteadOfComparing() throws IOException {
    // given
    command.run(List.of("write", "2026-02-24"));
    Files.writeString(
        first, Files.readString(first).replaceFirst(BLANK, "maybe,\n").replace(BLANK, "n,\n"));
    command.run(List.of("write", "2026-02-24", "second"));

    // when
    var result = command.run(List.of("compare", "2026-02-24"));

    // then
    assertThat(result)
        .isEqualTo(
            new Result(
                false,
                List.of(
                    "first sheet: item 1 https://settlements.example/larkspur-decision has the"
                        + " mark 'maybe', not y or n",
                    "second sheet: item 1 https://settlements.example/larkspur-decision is not labelled"
                        + " yet",
                    "second sheet: item 2 https://ledger.example/larkspur-fined is not labelled"
                        + " yet",
                    "second sheet: item 3 https://tollgate.example/larkspur-penalty is not labelled"
                        + " yet",
                    "second sheet: item 4 https://ledger.example/dunmore-live is not labelled"
                        + " yet",
                    "second sheet: item 5 https://tollgate.example/dunmore-launch is not labelled"
                        + " yet",
                    "second sheet: item 6 https://tollgate.example/agents-parking is not labelled"
                        + " yet",
                    "second sheet: item 7 https://ledger.example/larkspur-finance-chief is not labelled"
                        + " yet",
                    "second sheet: item 8 https://ledger.example/dunmore-first-day is not labelled"
                        + " yet")));
  }

  @Test
  void shouldNeverOverwriteASecondSheetWithLabels() throws IOException {
    // given
    command.run(List.of("write", "2026-02-24"));
    Files.writeString(first, Files.readString(first).replace(BLANK, "n,\n"));
    command.run(List.of("write", "2026-02-24", "second"));
    var labelled = Files.readString(second).replaceFirst(BLANK, "n,\n");
    Files.writeString(second, labelled);

    // when
    var result = command.run(List.of("write", "2026-02-24", "second"));

    // then
    assertThat(result)
        .isEqualTo(
            new Result(
                false, List.of("The sheet of 2026-02-24 has labels and is never overwritten")));
    assertThat(second).hasContent(labelled);
  }

  @Test
  void shouldNeverOverwriteASheetItCannotRead() throws IOException {
    // given
    Files.writeString(first, "my own notes\n");

    // when
    var result = command.run(List.of("write", "2026-02-24"));

    // then
    assertThat(result)
        .isEqualTo(
            new Result(
                false,
                List.of(
                    "The label sheet %s needs the columns [category, in scope, link]"
                        .formatted(first))));
    assertThat(first).hasContent("my own notes\n");
  }

  @ParameterizedTest
  @CsvSource({
    "2026-03-10,'The news day 2026-03-10 is not complete: authority MISSED_BETWEEN_CAPTURES,"
        + " tollgate MISSED_BETWEEN_CAPTURES'",
    "2026-02-01,The news day 2026-02-01 was not captured"
  })
  void shouldRefuseADayThatIsNotCompleteAndWriteNothing(String date, String message) {
    // when
    var result = command.run(List.of("write", date));

    // then
    assertThat(result).isEqualTo(new Result(false, List.of(message)));
    assertThat(corpus.resolve("labels")).isEmptyDirectory();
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
