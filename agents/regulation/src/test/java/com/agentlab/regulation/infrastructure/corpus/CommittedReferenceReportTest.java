package com.agentlab.regulation.infrastructure.corpus;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.test.eval.CheckedReference;
import com.agentlab.regulation.test.eval.Mention;
import com.agentlab.regulation.test.eval.ReferenceCheck;
import com.agentlab.regulation.test.eval.ReferenceReport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CommittedReferenceReportTest {

  private static final Path EVALS = Path.of("evals");
  private static final ReferenceCheck CHECK =
      ReferenceCheck.load(EVALS.resolve("reference-check.yaml"));

  private static final ReferenceCheck CHECK_OF_JAPAN =
      ReferenceCheck.load(EVALS.resolve("reference-check-japan.yaml"));

  private static List<Act> acts;

  @BeforeAll
  static void read() {
    acts = CorpusFolders.reading(Path.of("corpus")).read();
  }

  @Test
  void shouldBeWhatTheReaderMakesOfTheCorpusToday() throws IOException {
    // when
    var report = new ReferenceReport(acts, List.of(CHECK, CHECK_OF_JAPAN)).asMarkdown();

    // then
    assertThat(Files.readString(EVALS.resolve("reference-report.md"))).isEqualTo(report);
  }

  @Test
  void shouldCheckTheFortyMentionsItsSeedDraws() {
    // when
    var drawn = Mention.draw(acts.getFirst(), CHECK.seed(), 40);

    // then
    assertThat(CHECK.references()).extracting(CheckedReference::mention).isEqualTo(drawn);
  }

  @Test
  void shouldCheckTheFortyMentionsOfJapansActItsSeedDraws() {
    // when
    var drawn = Mention.draw(acts.getLast(), CHECK_OF_JAPAN.seed(), 40);

    // then
    assertThat(CHECK_OF_JAPAN.references()).extracting(CheckedReference::mention).isEqualTo(drawn);
  }
}
