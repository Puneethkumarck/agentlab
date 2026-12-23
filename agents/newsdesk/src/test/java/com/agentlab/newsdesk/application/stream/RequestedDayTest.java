package com.agentlab.newsdesk.application.stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class RequestedDayTest {

  static Stream<Arguments> texts() {
    var day = new RequestedDay.On(LocalDate.parse("2026-02-10"));
    return Stream.of(
        arguments("", new RequestedDay.Newest()),
        arguments("  ", new RequestedDay.Newest()),
        arguments("2026-02-10", day),
        arguments(" 2026-02-10 ", day),
        arguments("2026-02-30", new RequestedDay.Unreadable()),
        arguments("2026-02-10 fresh", new RequestedDay.Unreadable()),
        arguments("yesterday", new RequestedDay.Unreadable()));
  }

  @ParameterizedTest
  @MethodSource("texts")
  void shouldReadTheDayAfterTheCommand(String text, RequestedDay expected) {
    // when
    var day = RequestedDay.in(text);

    // then
    assertThat(day).isEqualTo(expected);
  }
}
