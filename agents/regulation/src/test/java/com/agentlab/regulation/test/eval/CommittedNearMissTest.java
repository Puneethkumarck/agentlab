package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.EvalFixtures.citing;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.evalCase;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;

import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class CommittedNearMissTest {

  private static final AnswerKey KEY = AnswerKey.load(Path.of("evals/must-cite.yaml"));

  static Stream<Arguments> similarProvisions() {
    return KEY.answers().entrySet().stream()
        .filter(answer -> answer.getValue().kind() == Kind.NEAR_MISS)
        .flatMap(answer ->
            answer.getValue().similar().stream()
                .map(similar -> Arguments.of(answer.getKey(), similar)));
  }

  @ParameterizedTest
  @MethodSource("similarProvisions")
  void shouldFailAnAnswerThatRestsOnTheSimilarProvision(String id, String similar) {
    // given
    var grader = new CitationGrader(KEY);
    var right = KEY.answers().get(id).mustCite().getFirst().provision();

    // when
    var failure = grader.failure(evalCase(id, "ANSWERED"), citing(similar, "Text"));

    // then
    assertThat(failure).contains("must cite: " + right);
  }
}
