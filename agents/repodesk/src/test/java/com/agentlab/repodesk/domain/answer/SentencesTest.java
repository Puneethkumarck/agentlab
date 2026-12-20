package com.agentlab.repodesk.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class SentencesTest {

  static Stream<Arguments> pairs() {
    return Stream.of(
        arguments("It holds.", " ", "It stops."),
        arguments("Does it hold?", " ", "It does."),
        arguments("It reads `results.md`.", " ", "It stops."),
        arguments("It holds (see the README.)", " ", "It stops."),
        arguments("It says \"stop.\"", " ", "It stops."),
        arguments("It says “stop.”", " ", "It stops."),
        arguments("It reads files, folders, etc.", " ", "It then stops."),
        arguments("It runs in the U.S.", " ", "It then stops."),
        arguments("It holds.", "\u00a0", "It stops."),
        arguments("上限は16です。", "", "設定は `x` です。"),
        arguments("「はい。」と言う。", "", "以上です。"),
        arguments("यह दस है।", "", "यह यहाँ है।"),
        arguments("上限は十です.", "", "設定はここです."),
        arguments("Այո։", " ", "Ոչ։"),
        arguments("Use plan B.", " ", "It is new."),
        arguments("هل يعمل؟", " ", "نعم."),
        arguments("यह चलता है।", " ", "यह रुकता है।"),
        arguments("It holds", "\n", "It stops"),
        arguments("One ` is open", "\n", "Another ` is open"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "See `a. B. c` for it.",
        "See results.md of the run.",
        "Drei Dateien, z. B. README.md, gelten.",
        "See `results.md` of the run.",
        "Version 2.4.1 costs 0.05 USD.",
        "Some names, e.g. the last one, are long.",
        "Files, folders, etc. are read.",
        "See https://github.com/acme/shop/blob/abc/README.md now."
      })
  void shouldNotEndASentenceInsideANameOrANumber(String text) {
    // when
    var sentences = Sentences.of(text);

    // then
    assertThat(sentences).containsExactly(text);
  }

  @ParameterizedTest
  @MethodSource("pairs")
  void shouldEndASentenceAtItsLastMark(String first, String between, String second) {
    // when
    var sentences = Sentences.of(first + between + second);

    // then
    assertThat(sentences).containsExactly(first, second);
  }

  @Test
  void shouldCountEachListItemAsASentence() {
    // when
    var sentences = Sentences.of("Three wait:\n- `one`\n* two\n3. three\n\nDone.");

    // then
    assertThat(sentences).containsExactly("Three wait:", "`one`", "two", "three", "Done.");
  }

  @ParameterizedTest
  @CsvSource(
      value = {
        "One. Two. Three.|One. Two. Three.",
        "One. Two. Three. Four.|One. Two. Three.",
        "See `a. B.` here. Two in results.md. Three! Four.|See `a. B.` here. Two in results.md. Three!",
        "''|''",
        "一。二。三。四。|一。二。三。"
      },
      delimiter = '|')
  void shouldFindTheEndOfTheThirdSentence(String text, String firstThree) {
    // when
    var end = Sentences.endOf(3, text);

    // then
    assertThat(text.substring(0, end)).isEqualTo(firstThree);
  }

  @ParameterizedTest
  @CsvSource(
      value = {
        "one two three|3",
        "one - two|2",
        "the `a b c` value|3",
        "holds.\u00a0It|2",
        "上限は十六です|4",
        "設定は `a b` です|4",
        "กขคงจฉ|2",
        "실행 한도는 열여섯|3",
        "''|0"
      },
      delimiter = '|')
  void shouldCountWords(String text, int expected) {
    // when
    var words = Sentences.words(text);

    // then
    assertThat(words).isEqualTo(expected);
  }
}
