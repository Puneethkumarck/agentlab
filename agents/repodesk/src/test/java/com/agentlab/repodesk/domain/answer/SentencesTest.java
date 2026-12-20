package com.agentlab.repodesk.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SentencesTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "See `a. B. c` for it.",
        "See results.md of the run.",
        "See `results.md` of the run.",
        "Version 2.4.1 costs 0.05 USD.",
        "Some names, e.g. the last one, are long.",
        "See https://github.com/acme/shop/blob/abc/README.md now."
      })
  void shouldNotEndASentenceInsideANameOrANumber(String text) {
    // when
    var sentences = Sentences.of(text);

    // then
    assertThat(sentences).hasSize(1);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "It holds. It stops.",
        "Does it hold? It does.",
        "It reads `results.md`. It stops.",
        "It holds (see the README.) It stops.",
        "It says \"stop.\" It stops.",
        "It says “stop.” It stops.",
        "It holds\nIt stops"
      })
  void shouldEndASentenceAtItsLastMark(String text) {
    // when
    var sentences = Sentences.of(text);

    // then
    assertThat(sentences).hasSize(2);
  }

  @Test
  void shouldCountEachListItemAsASentence() {
    // when
    var sentences = Sentences.of("Three wait:\n- one\n* two\n3. three\n\nDone.");

    // then
    assertThat(sentences).isEqualTo(List.of("Three wait:", "one", "two", "three", "Done."));
  }

  @ParameterizedTest
  @CsvSource({"one two three,3", "one - two,2", "the `a b c` value,3", "'',0"})
  void shouldCountWords(String text, int expected) {
    // when
    var words = Sentences.of(text).stream().mapToInt(Sentences::words).sum();

    // then
    assertThat(words).isEqualTo(expected);
  }
}
