package com.agentlab.regulation.domain.answer;

import static com.agentlab.regulation.test.fixtures.AnswerFixtures.STEP_OF_THE_ANSWER;
import static com.agentlab.regulation.test.fixtures.AnswerFixtures.claiming;
import static com.agentlab.regulation.test.fixtures.AnswerFixtures.givenTheTestAndTheOtherLaw;
import static com.agentlab.regulation.test.fixtures.AnswerFixtures.missing;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AnswerValidatorTest {

  private final AnswerValidator validator = new AnswerValidator();

  @ParameterizedTest
  @MethodSource
  void shouldFindNoProblem(FinalAnswer answer) {
    // when
    var problems = validator.problems(answer, givenTheTestAndTheOtherLaw(), STEP_OF_THE_ANSWER);

    // then
    assertThat(problems).isEmpty();
  }

  static Stream<FinalAnswer> shouldFindNoProblem() {
    return Stream.of(
        claiming("Each lantern is tested.", "lantern:3(1)(a)", "lantern:3(2)"),
        missing("the fine for bells", null),
        missing("the rules on interest", "Regulation (EU) 2023/1114"));
  }

  @ParameterizedTest
  @MethodSource
  void shouldNameEachProblem(FinalAnswer answer, List<String> expected) {
    // when
    var problems = validator.problems(answer, givenTheTestAndTheOtherLaw(), STEP_OF_THE_ANSWER);

    // then
    assertThat(problems).isEqualTo(expected);
  }

  static Stream<Arguments> shouldNameEachProblem() {
    var claim = new Claim("Tested.", List.of("lantern:3(1)(a)"));
    return Stream.of(
        arguments(
            new FinalAnswer(List.of(), null, null),
            List.of("The answer has neither claims nor notFound")),
        arguments(
            new FinalAnswer(List.of(claim), "the fine", null),
            List.of("The answer has both claims and notFound; give one of them")),
        arguments(
            new FinalAnswer(List.of(claim), null, "Regulation (EU) 2023/1114"),
            List.of("outsideAct goes only with notFound")),
        arguments(claiming(" ", "lantern:3(1)(a)"), List.of("Claim 1 has no text")),
        arguments(claiming("Tested."), List.of("Claim 1 cites nothing")),
        arguments(
            claiming("Tested.", "Article 3", "lantern:3(1)"),
            List.of(
                "Claim 1 cites \"Article 3\", which is not an address such as a tool returns",
                "Claim 1 cites lantern:3(1), which this run did not give you in full before the"
                    + " answer")),
        arguments(
            missing("m".repeat(201), null),
            List.of("notFound is longer than 200 characters; name the part in a few words")),
        arguments(
            missing("payment services", "Directive (EU) 2015/2366"),
            List.of(
                "outsideAct \"Directive (EU) 2015/2366\" is in no text this run showed you; name an"
                    + " act as a provision writes it, or leave it out")));
  }
}
