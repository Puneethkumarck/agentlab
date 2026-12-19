package com.agentlab.newsdesk.infrastructure.corpus;

import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.MORNING;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.NOON;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.capture;
import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.feed;
import static com.agentlab.newsdesk.test.fixtures.FeedBodyFixtures.ITEM_LINK;
import static com.agentlab.newsdesk.test.fixtures.FeedBodyFixtures.itemDated;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.domain.exceptions.CorpusUnreadableException;
import com.agentlab.newsdesk.domain.newsday.CapturedItem;
import com.agentlab.newsdesk.domain.newsday.ItemLink;
import com.agentlab.newsdesk.test.fixtures.CorpusFolder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CorpusReaderTest {

  private static final String BODY = itemDated("Tue, 12 May 2026 05:00:00 GMT");
  private static final CapturedItem ITEM =
      new CapturedItem(new ItemLink(ITEM_LINK), "Item", "", MORNING.minusSeconds(3600));

  @TempDir private Path directory;
  private CorpusFolder corpus;
  private CorpusReader reader;

  @BeforeEach
  void setUp() {
    var properties = new CorpusProperties(directory, 100);
    corpus = new CorpusFolder(directory);
    reader = new CorpusReader(properties, new FeedParser(properties));
  }

  @Test
  void shouldReadCapturesInTimeOrderAndKeepFailedFetchesWithoutItems() throws IOException {
    // given
    corpus.capture(
        "2026-05-12T1200",
        """
        2026-05-12T12:00:01Z 200 9 tollgate-1 https://tollgate.example/rss ab
        2026-05-12T12:00:02Z 200 9 tollgate-2 https://tollgate.example/rss?page=2 cd
        2026-05-12T12:00:03Z 429 9 ledger https://ledger.example/rss ef
        2026-05-12T12:00:04Z error 0 bankoffice https://bankoffice.example/rss -
        """);
    corpus.body("2026-05-12T1200", "tollgate-1", BODY);
    corpus.body("2026-05-12T1200", "tollgate-2", "not a feed");
    corpus.body("2026-05-12T1200", "ledger", BODY);
    corpus.capture(
        "2026-05-12T0600", "2026-05-12T06:00:01Z 200 9 ledger https://ledger.example/rss\n");
    corpus.body("2026-05-12T0600", "ledger", BODY);
    Files.createDirectories(directory.resolve("captures/early"));
    Files.createDirectories(directory.resolve("captures/2026-02-30T1200"));
    Files.createDirectories(directory.resolve("captures/2026-05-12T2460"));
    Files.writeString(directory.resolve("captures/2026-05-12T0700"), "a file");

    // when
    var captures = reader.capturesUpTo(NOON);

    // then
    assertThat(captures)
        .containsExactly(
            capture(MORNING, feed("ledger", ITEM)),
            capture(
                NOON,
                feed("tollgate", ITEM),
                feed("tollgate"),
                feed("ledger"),
                feed("bankoffice")));
  }

  @Test
  void shouldNotReadCapturesTakenLater() throws IOException {
    // given
    corpus.capture(
        "2026-05-12T1200", "2026-05-12T12:00:01Z 429 9 ledger https://ledger.example/\n");
    corpus.capture("2026-05-12T1201", "not a manifest\n");

    // when
    var captures = reader.capturesUpTo(NOON);

    // then
    assertThat(captures).containsExactly(capture(NOON, feed("ledger")));
  }

  @ParameterizedTest
  @CsvSource({"2026-05-12T11:59:00Z, true", "2026-05-12T12:00:00Z, false"})
  void shouldTellWhetherLaterCaptureExists(Instant time, boolean exists) throws IOException {
    // given
    corpus.capture("2026-05-12T1200", "not a manifest\n");

    // when
    var later = reader.hasCaptureAfter(time);

    // then
    assertThat(later).isEqualTo(exists);
  }

  @Test
  void shouldFailNamingManifestWhenItNamesNoFeed() throws IOException {
    // given
    var manifest = corpus.capture("2026-05-12T0600", "");

    // when/then
    assertThatThrownBy(() -> reader.capturesUpTo(NOON))
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessage("The capture manifest %s names no feed".formatted(manifest));
  }

  @Test
  void shouldFailNamingFolderWhenCapturesAreMissing() {
    // when/then
    assertThatThrownBy(() -> reader.capturesUpTo(NOON))
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessage("Could not read the news corpus at %s".formatted(directory.resolve("captures")))
        .hasCauseInstanceOf(IOException.class);
  }

  @Test
  void shouldFailNamingManifestWhenLineIsMalformed() throws IOException {
    // given
    var manifest =
        corpus.capture(
            "2026-05-12T0600",
            "2026-05-12T06:00:01Z 429 9 ledger https://ledger.example/rss\n200 ledger\n");

    // when/then
    assertThatThrownBy(() -> reader.capturesUpTo(NOON))
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessage("Line 2 of the capture manifest %s is malformed".formatted(manifest));
  }

  @Test
  void shouldFailNamingFileWhenFetchedBodyIsMissing() throws IOException {
    // given
    var manifest =
        corpus.capture(
            "2026-05-12T0600", "2026-05-12T06:00:01Z 200 9 ledger https://ledger.example/rss\n");

    // when/then
    assertThatThrownBy(() -> reader.capturesUpTo(NOON))
        .isInstanceOf(CorpusUnreadableException.class)
        .hasMessage(
            "Could not read the news corpus at %s".formatted(manifest.resolveSibling("ledger.xml")))
        .hasCauseInstanceOf(IOException.class);
  }
}
