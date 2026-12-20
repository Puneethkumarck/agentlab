package com.agentlab.repodesk.domain.answer;

import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.TABLE;
import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.answerWith;
import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.table;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class AnswerValidatorTest {

  private static final String LINK = "https://github.com/acme/shop/blob/abc/README.md";
  private static final List<Source> READ = List.of(new Source("README.md", LINK));

  private final AnswerValidator validator = new AnswerValidator();

  static Stream<Arguments> invalidAnswers() {
    return Stream.of(
        arguments(
            new FinalAnswer(null, "Plain", "Details", null, List.of(1), null),
            "The kind is missing or unknown; give status, problem, code or explanation"),
        arguments(
            new FinalAnswer(AnswerKind.CODE, "", "Details", null, List.of(1), null),
            "The plain part is empty"),
        arguments(
            new FinalAnswer(AnswerKind.CODE, "Plain", " ", null, List.of(1), null),
            "The details are empty"),
        arguments(
            new FinalAnswer(AnswerKind.CODE, "Plain", "Details", null, List.of(), null),
            "The answer names no source"),
        arguments(
            new FinalAnswer(AnswerKind.CODE, "Plain", "Details", null, List.of(1, 2), null),
            "Source 2 was not read in this run"),
        arguments(
            new FinalAnswer(AnswerKind.CODE, "Plain", "Details", null, List.of(0, 1), null),
            "Source 0 was not read in this run"),
        arguments(
            new FinalAnswer(
                AnswerKind.CODE, "Plain", "Details", null, Arrays.asList(1, null), null),
            "A source number is empty"),
        arguments(
            new FinalAnswer(
                AnswerKind.CODE, "Plain", "word word\n".repeat(90), null, List.of(1), null),
            "The answer has 181 words; at most 180 are allowed, and about 120 is right"),
        arguments(
            new FinalAnswer(AnswerKind.CODE, "", "", null, List.of(1), "the limit"),
            "A not-found answer holds only the missing part"),
        arguments(
            new FinalAnswer(AnswerKind.CODE, "Plain", "", null, List.of(), "the limit"),
            "A not-found answer holds only the missing part"),
        arguments(
            new FinalAnswer(null, "", "", null, List.of(), "x".repeat(201)),
            "The missing part is longer than 200 characters; name it in a few words"),
        arguments(
            new FinalAnswer(null, "", "", null, List.of(), "see https://evil.example"),
            "The text holds a link to something that was not read: https://evil.example"));
  }

  static Stream<Arguments> invalidTables() {
    return Stream.of(
        arguments(
            table(2, "open"), "The table has 2 rows; give 3 to 10, or use a list in the details"),
        arguments(
            table(11, "open"), "The table has 11 rows; give 3 to 10, or use a list in the details"),
        arguments(
            new AnswerTable(List.of("A"), List.of(List.of("1"), List.of("2"), List.of("3"))),
            "The table has 1 columns; give 2 to 4"),
        arguments(
            new AnswerTable(
                List.of("A", "B", "C", "D", "E"),
                Collections.nCopies(3, List.of("1", "2", "3", "4", "5"))),
            "The table has 5 columns; give 2 to 4"),
        arguments(
            new AnswerTable(
                List.of("A", "B"), List.of(List.of("1", "2"), List.of("1"), List.of("1", "2"))),
            "Each row of the table needs one cell for each column"),
        arguments(
            table(3, "word ".repeat(25) + "end"), "The table has 83 words; at most 80 are allowed"),
        arguments(
            table(3, "x".repeat(400)), "The table has 1216 characters; at most 1000 are allowed"),
        arguments(
            AnswerTable.of(List.of("A", " "), Collections.nCopies(3, List.of("1", "2"))),
            "Each column of the table needs a name of its own"),
        arguments(
            AnswerTable.of(List.of("A", "A"), Collections.nCopies(3, List.of("1", "2"))),
            "Each column of the table needs a name of its own"),
        arguments(
            table(3, "https://evil.example"),
            "The text holds a link to something that was not read: https://evil.example"),
        arguments(
            table(3, "@`channel`"),
            "The text notifies people; leave out @channel, @here and mentions"));
  }

  static Stream<AnswerTable> validTables() {
    return Stream.of(
        table(3, "open"),
        table(10, "open"),
        table(3, "word ".repeat(25)),
        table(3, LINK),
        new AnswerTable(
            List.of("A", "B", "C", "D"), Collections.nCopies(3, List.of("1", "2", "3", "4"))));
  }

  static Stream<Arguments> sentencesAtTheLimit() {
    return Stream.of(
        arguments("word ".repeat(25) + ".", "Details"),
        arguments("Plain", "word ".repeat(24) + "`a b c`."),
        arguments("Plain", "Ten wait:\n" + "- an item of a list\n".repeat(10)),
        arguments("word ".repeat(20) + "of results.md. " + "word ".repeat(20), "Details"));
  }

  @ParameterizedTest
  @MethodSource("invalidTables")
  void shouldNameTheProblemOfATable(AnswerTable table, String problem) {
    // when
    var problems = validator.problems(answerWith(table), READ);

    // then
    assertThat(problems).containsExactly(problem);
  }

  @ParameterizedTest
  @MethodSource("validTables")
  void shouldAcceptATableWithinItsLimits(AnswerTable table) {
    // when
    var problems = validator.problems(answerWith(table), READ);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldNotCountTheWordsOfATableTowardTheText() {
    // given
    var text = "word word\n".repeat(89);
    var answer =
        new FinalAnswer(AnswerKind.STATUS, "Plain", text, table(10, "open"), List.of(1), null);

    // when
    var problems = validator.problems(answer, READ);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldRefuseATableBesideAMissingPart() {
    // given
    var answer = new FinalAnswer(null, "", "", TABLE, List.of(), "the refund limit");

    // when
    var problems = validator.problems(answer, READ);

    // then
    assertThat(problems).containsExactly("A not-found answer holds only the missing part");
  }

  @ParameterizedTest
  @MethodSource("sentencesAtTheLimit")
  void shouldAcceptSentencesOfUpToTwentyFiveWords(String plain, String details) {
    // given
    var answer = new FinalAnswer(AnswerKind.CODE, plain, details, null, List.of(1), null);

    // when
    var problems = validator.problems(answer, READ);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldNameEachLongSentenceOfBothParts() {
    // given
    var answer =
        new FinalAnswer(
            AnswerKind.CODE,
            "Short one. The first goes " + "on ".repeat(22) + "here.",
            "- The second in version 2.4.1 of `results.md` " + "goes ".repeat(19),
            null,
            List.of(1),
            null);

    // when
    var problems = validator.problems(answer, READ);

    // then
    assertThat(problems)
        .containsExactly(
            "A sentence has 26 words; at most 25 are allowed. Split it, or make a list of it:"
                + " \"The first goes on on on on on ...\"",
            "A sentence has 26 words; at most 25 are allowed. Split it, or make a list of it:"
                + " \"The second in version 2.4.1 of `results.md` goes ...\"");
  }

  @Test
  void shouldNotCheckTheSentencesOfTheMissingPart() {
    // given
    var answer = new FinalAnswer(null, "", "", null, List.of(), "word ".repeat(30));

    // when
    var problems = validator.problems(answer, READ);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldAcceptAnAnswerThatLinksOnlyToWhatWasRead() {
    // given
    var answer =
        new FinalAnswer(AnswerKind.CODE, "Five.", "See " + LINK + ".", null, List.of(1), null);

    // when
    var problems = validator.problems(answer, READ);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldAcceptANotFoundAnswer() {
    // given
    var answer = new FinalAnswer(null, "", "", null, List.of(), "the refund limit");

    // when
    var problems = validator.problems(answer, List.of());

    // then
    assertThat(problems).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("invalidAnswers")
  void shouldNameTheProblem(FinalAnswer answer, String problem) {
    // when
    var problems = validator.problems(answer, READ);

    // then
    assertThat(problems).containsExactly(problem);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "https://evil.example/x",
        "HTTP://evil.example",
        "www.evil.example",
        "mailto:a@evil.example",
        "slack://open",
        "https://github.com/acme/shop/blob/abc/README.md.evil"
      })
  void shouldRefuseOtherLinks(String link) {
    // given
    var answer =
        new FinalAnswer(AnswerKind.CODE, "Plain", "See " + link + " now", null, List.of(1), null);

    // when
    var problems = validator.problems(answer, READ);

    // then
    assertThat(problems)
        .containsExactly("The text holds a link to something that was not read: " + link);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"List<@Nullable String>", "<!-- note -->", "@Channel", "ops@here.example"})
  void shouldAcceptCodeThatOnlyLooksLikeAMention(String code) {
    // given
    var answer = new FinalAnswer(AnswerKind.CODE, "Plain", "See " + code, null, List.of(1), null);

    // when
    var problems = validator.problems(answer, READ);

    // then
    assertThat(problems).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "@channel",
        "@here",
        "(@everyone)",
        "<!channel>",
        "<!here|here>",
        "<!subteam^S1>",
        "<@U1>"
      })
  void shouldRefuseTextThatNotifiesPeople(String call) {
    // given
    var answer =
        new FinalAnswer(AnswerKind.CODE, "Look " + call, "Details", null, List.of(1), null);

    // when
    var problems = validator.problems(answer, READ);

    // then
    assertThat(problems)
        .containsExactly("The text notifies people; leave out @channel, @here and mentions");
  }
}
