package com.agentlab.repodesk.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class AnswerKindTest {

  @ParameterizedTest
  @CsvSource({
    "status, STATUS",
    "problem, PROBLEM",
    "code, CODE",
    "explanation, EXPLANATION",
    "' Status', STATUS"
  })
  void shouldKnowItsFourWords(String word, AnswerKind expected) {
    // when
    var kind = AnswerKind.named(word);

    // then
    assertThat(kind).contains(expected);
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "product", "status, code"})
  void shouldKnowNoOtherWord(String word) {
    // when
    var kind = AnswerKind.named(word);

    // then
    assertThat(kind).isEmpty();
  }

  @Test
  void shouldWriteItsWordInSmallLetters() {
    // when
    var word = AnswerKind.EXPLANATION.word();

    // then
    assertThat(word).isEqualTo("explanation");
  }
}
