package com.agentlab.newsdesk.test.eval;

import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.DAY;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.NOTHING_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.domain.digest.EditorVerdict;

import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EditorGraderTest {

  static Stream<Arguments> verdicts() {
    return Stream.of(
        arguments(
            Map.of(DAY.question(), new EditorVerdict(true, 9, 1)),
            Map.of(DigestResultsTable.EDITOR_PASS, 1.0, DigestResultsTable.REWRITES, 1.0)),
        arguments(
            Map.of(DAY.question(), new EditorVerdict(false, 6, 2)),
            Map.of(DigestResultsTable.EDITOR_PASS, 0.0, DigestResultsTable.REWRITES, 2.0)),
        arguments(Map.of("another day", new EditorVerdict(true, 9, 0)), Map.of()));
  }

  @ParameterizedTest
  @MethodSource("verdicts")
  void shouldMeasureTheEditorOfTheDay(
      Map<String, EditorVerdict> verdicts, Map<String, Double> expected) {
    // when
    var metrics = new EditorGrader(verdicts).metrics(DAY, NOTHING_FOUND);

    // then
    assertThat(metrics).isEqualTo(expected);
  }
}
