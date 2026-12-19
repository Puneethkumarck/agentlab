package com.agentlab.newsdesk.infrastructure.corpus;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ManifestEntryTest {

  @ParameterizedTest
  @CsvSource({
    "2026-05-12T06:00:01Z 200 512 ledger https://ledger.example/rss, 200, ledger",
    "2026-05-12T06:00:01Z 429 17 ledger https://ledger.example/rss ab12, 429, ledger",
    "2026-05-12T06:00:01Z robots 0 ledger https://ledger.example/rss -, robots, ledger"
  })
  void shouldReadLinesOfFiveAndSixColumns(String line, String status, String name) {
    // when
    var entry = ManifestEntry.parse(line);

    // then
    assertThat(entry).hasValue(new ManifestEntry(status, name));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "2026-05-12T06:00:01Z 200 512 ledger",
        "2026-05-12T06:00:01Z 200 512 ledger https://ledger.example/rss ab12 more",
        "2026-05-12T06:00:01Z 200 512 ../ledger https://ledger.example/rss ab12",
        "ledger"
      })
  void shouldRejectAnyOtherLine(String line) {
    // when
    var entry = ManifestEntry.parse(line);

    // then
    assertThat(entry).isEmpty();
  }

  @ParameterizedTest
  @CsvSource({
    "pymnts-1, pymnts",
    "pymnts-12, pymnts",
    "pymnts-agentic-ai, pymnts-agentic-ai",
    "bis, bis",
    "web3, web3"
  })
  void shouldCountPagesAsOneFeed(String name, String feed) {
    // given
    var entry = new ManifestEntry("200", name);

    // when
    var result = entry.feed();

    // then
    assertThat(result).isEqualTo(feed);
  }

  @Test
  void shouldNotCountFailedFetchAsFetched() {
    // given
    var entry = new ManifestEntry("429", "ledger");

    // when
    var fetched = entry.isFetched();

    // then
    assertThat(fetched).isFalse();
  }
}
