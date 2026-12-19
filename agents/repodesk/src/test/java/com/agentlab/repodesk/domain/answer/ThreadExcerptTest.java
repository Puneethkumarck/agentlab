package com.agentlab.repodesk.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.answer.ThreadExcerpt.Line;

import java.util.List;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class ThreadExcerptTest {

  private static final String ANNA = "U0ANNA001";
  private static final String BEN = "U0BEN0002";
  private static final ToIntFunction<Object> LENGTH = text -> text.toString().length();

  @Test
  void shouldTellTheWritersApartWithoutTheirIds() {
    // given
    var question =
        new Question(
            "And now?",
            BEN,
            List.of(
                new ThreadMessage(Writer.person(ANNA), "@U0BEN0002 what is the limit?"),
                new ThreadMessage(Writer.AGENT, "It is 40."),
                new ThreadMessage(Writer.APP, "Build passed"),
                new ThreadMessage(Writer.person(BEN), "Thanks, ask @U0CARL003 in @UPPERCASE")));
    var expected =
        new ThreadExcerpt(
            List.of(
                new Line("person 1", "@person 2 what is the limit?", null),
                new Line("you", "It is 40.", null),
                new Line("another app", "Build passed", null),
                new Line("person 2", "Thanks, ask @someone in @UPPERCASE", null)),
            0,
            "person 2");

    // when
    var excerpt = ThreadExcerpt.of(question, 6_000, LENGTH);

    // then
    assertThat(excerpt).isEqualTo(expected);
  }

  @Test
  void shouldNumberAnAskerWhoHasNotWrittenBefore() {
    // given
    var question =
        new Question("And now?", BEN, List.of(new ThreadMessage(Writer.person(ANNA), "Hello")));

    // when
    var excerpt = ThreadExcerpt.of(question, 6_000, LENGTH);

    // then
    assertThat(excerpt.asker()).isEqualTo("person 2");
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
            "person 1");

    // when
    var excerpt = ThreadExcerpt.of(new Question("And?", ANNA, messages), 1_000, LENGTH);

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
            "person 1");

    // when
    var excerpt = ThreadExcerpt.of(new Question("And?", ANNA, messages), 1_000, LENGTH);

    // then
    assertThat(excerpt).isEqualTo(expected);
  }
}
