package com.agentlab.newsdesk.infrastructure.corpus;

import static com.agentlab.newsdesk.test.fixtures.CaptureFixtures.SOME_DAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.domain.newsday.FeedGap;
import com.agentlab.newsdesk.domain.newsday.GapReason;
import com.agentlab.newsdesk.domain.newsday.NewsDayCompleteness;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.TooManyGaps;
import com.agentlab.newsdesk.test.fixtures.CorpusFolder;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CorpusNewsDayAdapterTest {

  @TempDir private Path directory;

  @Test
  void shouldNotReadCorruptCaptureTakenAfterDeadline() throws IOException {
    // given
    var properties = new CorpusProperties(directory, 100);
    var newsDays =
        new CorpusNewsDayAdapter(
            new CorpusReader(properties, new FeedParser(properties)),
            new NewsDayCompleteness(Duration.ofDays(2), new BigDecimal("0.5")));
    var corpus = new CorpusFolder(directory);
    corpus.capture(
        "2026-05-12T1200", "2026-05-12T12:00:01Z 429 9 ledger https://ledger.example/\n");
    corpus.capture("2026-05-15T0001", "not a manifest\n");

    // when
    var state = newsDays.newsDay(SOME_DAY);

    // then
    assertThat(state)
        .isEqualTo(
            new TooManyGaps(SOME_DAY, List.of(new FeedGap("ledger", GapReason.NO_ITEMS_CAPTURED))));
  }
}
