package com.agentlab.regulation.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SavedRunTest {

  private static final SavedRun RUN =
      SavedRun.begun(
          new SavedRunId("my-run"), new Question("Why?", List.of("bells", "lamps")), "v1");

  static Stream<Arguments> questions() {
    return Stream.of(
        Arguments.of(new Question("Why?", List.of("bells", "lamps")), true),
        Arguments.of(new Question("Why?", List.of("lamps", "bells", "lamps")), true),
        Arguments.of(new Question("Why?", List.of("bells")), false),
        Arguments.of(new Question("Why?", List.of()), false),
        Arguments.of(new Question("Why not?", List.of("bells", "lamps")), false));
  }

  @ParameterizedTest
  @MethodSource("questions")
  void shouldKnowItsQuestionWhateverTheOrderOfTheActs(Question question, boolean expected) {
    // when
    var asks = RUN.asks(question);

    // then
    assertThat(asks).isEqualTo(expected);
  }

  @Test
  void shouldKeepItsOriginWhileItIsGoing() {
    // given
    var point = new BranchPoint(new SavedRunId("first"), 2);

    // when
    var going = RUN.from(point).stillGoing();

    // then
    assertThat(going.origin()).isEqualTo(point);
    assertThat(going.isGoing()).isTrue();
  }
}
