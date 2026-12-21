package com.agentlab.repodesk.test.eval;

import static com.agentlab.repodesk.test.fixtures.EvalFixtures.CASE;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.LIMITS;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.answered;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.ended;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class StyleGraderTest {

  private static final StyleGrader STYLE = new StyleGrader();

  @Test
  void shouldNotEndASentenceInsideCodeANumberOrAFileName() {
    // given
    var run =
        answered(
            "See `a. B. c` in results.md of version 2.4.1, e.g. the last row.", "Done.", LIMITS);

    // when
    var metrics = STYLE.metrics(CASE, run);

    // then
    assertThat(metrics).containsEntry(StyleGrader.SENTENCES, 2.0);
  }

  @Test
  void shouldCountEachListItemAsASentence() {
    // when
    var metrics =
        STYLE.metrics(CASE, answered("Three wait:\n- one\n- two\n3. three", "Done.", LIMITS));

    // then
    assertThat(metrics).containsEntry(StyleGrader.SENTENCES, 5.0);
  }

  @Test
  void shouldCountLongAndPassiveSentences() {
    // given
    var run =
        answered("word ".repeat(26) + ".", "The limit is set here. It holds. It was kept.", LIMITS);

    // when
    var metrics = STYLE.metrics(CASE, run);

    // then
    assertThat(metrics)
        .isEqualTo(
            Map.of(StyleGrader.SENTENCES, 4.0, StyleGrader.LONG, 1.0, StyleGrader.PASSIVE, 2.0));
  }

  @Test
  void shouldMeasureNothingWithoutAnAnswer() {
    // when
    var metrics = STYLE.metrics(CASE, ended("NOT_FOUND", "Nothing was found."));

    // then
    assertThat(metrics).isEmpty();
  }
}
