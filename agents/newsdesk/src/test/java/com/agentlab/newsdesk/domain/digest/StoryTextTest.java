package com.agentlab.newsdesk.domain.digest;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.SUMMARY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class StoryTextTest {

  static Stream<Arguments> texts() {
    var topics = List.of(Topic.STABLECOIN);
    return Stream.of(
        arguments(new StoryText(3, topics, SUMMARY), List.of()),
        arguments(new StoryText(3, List.of(), SUMMARY), List.of("story 3 has no topic")),
        arguments(new StoryText(3, topics, " "), List.of("story 3 has no summary")));
  }

  @ParameterizedTest
  @MethodSource("texts")
  void shouldNameWhatAWrittenStoryLacks(StoryText text, List<String> expected) {
    // when
    var problems = text.problems();

    // then
    assertThat(problems).isEqualTo(expected);
  }
}
