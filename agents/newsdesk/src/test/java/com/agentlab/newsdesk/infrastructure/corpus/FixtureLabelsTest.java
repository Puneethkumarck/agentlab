package com.agentlab.newsdesk.infrastructure.corpus;

import static com.agentlab.newsdesk.test.fixtures.FixtureDays.DIRECTORY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.domain.label.LabelPass;
import com.agentlab.newsdesk.domain.label.LabelRow;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class FixtureLabelsTest {

  private final CsvLabelSheetAdapter sheets =
      new CsvLabelSheetAdapter(new CorpusProperties(DIRECTORY, 500));

  static Stream<Arguments> outOfScope() {
    return Stream.of(
        arguments(
            "2026-02-10",
            10,
            List.of(
                "https://settlements.example/wallet-recovery",
                "https://tollgate.example/orrin-cross-border",
                "https://ledger.example/miners-summit",
                "https://authority.example/token-custody-answers",
                "https://bankoffice.example/2026-13.html")),
        arguments(
            "2026-02-13",
            4,
            List.of(
                "https://ledger.example/veldt-fifth-day",
                "https://tollgate.example/mapletree-bakery",
                "https://ledger.example/heron-painting",
                "https://tollgate.example/halden-cycling")),
        arguments(
            "2026-02-17",
            5,
            List.of(
                "https://settlements.example/instant-limits",
                "https://ledger.example/reader-notice",
                "https://ledger.example/note-to-editor")),
        arguments(
            "2026-02-20",
            14,
            List.of("https://ledger.example/veldt-jump", "https://ledger.example/halden-game")),
        arguments("2026-02-24", 8, List.of("https://ledger.example/larkspur-finance-chief")),
        arguments("2026-03-03", 5, List.of("https://authority.example/board-minutes")));
  }

  @ParameterizedTest
  @MethodSource("outOfScope")
  void shouldLabelOnlyTheseItemsOutOfScope(String date, int items, List<String> links) {
    // when
    var sheet = sheets.find(LocalDate.parse(date), LabelPass.FIRST).orElseThrow();

    // then
    assertThat(sheet.rows()).hasSize(items);
    assertThat(sheet.rows())
        .filteredOn(row -> "n".equals(row.inScope()))
        .extracting(LabelRow::link)
        .containsExactlyElementsOf(links);
  }
}
