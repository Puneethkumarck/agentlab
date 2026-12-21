package com.agentlab.repodesk.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.answer.ThreadExcerpt.Line;

import java.util.List;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class ThreadExcerptTest {

  private static final String AGENT = "U0AGENT00";
  private static final String ANNA = "U0ANNA001";
  private static final String BEN = "U0BEN0002";
  private static final ToIntFunction<Object> LENGTH = text -> text.toString().length();

  @Test
  void shouldTellTheWritersApartWithoutTheirIds() {
    // given
    var question =
        Question.of(MentionMark.of(AGENT) + " what did " + MentionMark.of(ANNA) + " mean?", BEN);
    var thread =
        new SlackThread(
            AGENT,
            List.of(
                new ThreadMessage(Writer.person(ANNA), MentionMark.of(BEN) + " what is the limit?"),
                new ThreadMessage(Writer.AGENT, "It is 40."),
                new ThreadMessage(Writer.APP, "Build passed"),
                new ThreadMessage(
                    Writer.person(BEN),
                    "_Thanks " + MentionMark.of("USLACKBOT") + "_ in @UPPERCASE1")));
    var expected =
        new ThreadExcerpt(
            List.of(
                new Line("person 1", "@person 2 what is the limit?", null),
                new Line("you", "It is 40.", null),
                new Line("another app", "Build passed", null),
                new Line("person 2", "_Thanks @someone_ in @UPPERCASE1", null)),
            0,
            "person 2",
            "what did @person 1 mean?");

    // when
    var excerpt = ThreadExcerpt.of(question, thread, 6_000, LENGTH);

    // then
    assertThat(excerpt).isEqualTo(expected);
  }

  @Test
  void shouldNumberAnAskerWhoHasNotWrittenBefore() {
    // given
    var question = Question.of("And now?", BEN);
    var thread = new SlackThread(AGENT, List.of(new ThreadMessage(Writer.person(ANNA), "Hello")));
    var expected =
        new ThreadExcerpt(List.of(new Line("person 1", "Hello", null)), 0, "person 2", "And now?");

    // when
    var excerpt = ThreadExcerpt.of(question, thread, 6_000, LENGTH);

    // then
    assertThat(excerpt).isEqualTo(expected);
  }

  @Test
  void shouldKeepTheFirstMessageAndTheNewestOfALongThread() {
    // given
    var text = "x".repeat(100);
    var messages =
        IntStream.range(0, 20)
            .mapToObj(number -> new ThreadMessage(Writer.person(ANNA), number + text))
            .toList();
    var expected =
        new ThreadExcerpt(
            List.of(
                new Line("person 1", 0 + text, null),
                new Line("person 1", 17 + text, null),
                new Line("person 1", 18 + text, null),
                new Line("person 1", 19 + text, null)),
            16,
            "person 1",
            "And?");

    // when
    var excerpt =
        ThreadExcerpt.of(
            Question.of("And?", ANNA), new SlackThread(AGENT, messages), 1_000, LENGTH);

    // then
    assertThat(excerpt).isEqualTo(expected);
  }

  @Test
  void shouldShortenAMessageThatTakesMoreThanAQuarter() {
    // given
    var messages =
        List.of(
            new ThreadMessage(Writer.person(ANNA), "a".repeat(900)),
            new ThreadMessage(Writer.person(BEN), "short"));
    var expected =
        new ThreadExcerpt(
            List.of(
                new Line("person 1", "a".repeat(150), "the first 150 of 900 characters"),
                new Line("person 2", "short", null)),
            0,
            "person 1",
            "And?");

    // when
    var excerpt =
        ThreadExcerpt.of(
            Question.of("And?", ANNA), new SlackThread(AGENT, messages), 1_000, LENGTH);

    // then
    assertThat(excerpt).isEqualTo(expected);
  }
}
