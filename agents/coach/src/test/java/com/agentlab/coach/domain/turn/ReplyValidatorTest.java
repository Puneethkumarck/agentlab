package com.agentlab.coach.domain.turn;

import static com.agentlab.coach.domain.turn.ReplyValidator.MAX_MISSING_PART_CHARS;
import static com.agentlab.coach.test.fixtures.TurnFixtures.missing;
import static com.agentlab.coach.test.fixtures.TurnFixtures.replying;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ReplyValidatorTest {

  private static final int STEP_OF_THE_ANSWER = 2;

  private final ReplyValidator validator = new ReplyValidator();
  private final GivenConcepts given = new GivenConcepts(Set.of("launch"));

  @Test
  void shouldTakeAConceptReadInAnEarlierStep() {
    // given
    given.add("wind", 1);

    // when
    var problems = validator.problems(replying("Watch the leaves.", "wind"), given, 2);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldTakeAConceptThatAnEarlierTurnUsed() {
    // when
    var problems =
        validator.problems(replying("Back to the wind.", "launch"), given, STEP_OF_THE_ANSWER);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldTakeAReplyThatTeachesNothing() {
    // when
    var problems = validator.problems(replying("Noted."), given, STEP_OF_THE_ANSWER);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldRefuseAConceptThatWasNotRead() {
    // when
    var problems =
        validator.problems(replying("Watch the leaves.", "wind"), given, STEP_OF_THE_ANSWER);

    // then
    assertThat(problems)
        .containsExactly(
            "concepts names \"wind\", which you did not read before this answer and no earlier"
                + " turn used");
  }

  @Test
  void shouldRefuseAConceptReadInTheStepOfTheAnswer() {
    // given
    given.add("wind", STEP_OF_THE_ANSWER);

    // when
    var problems =
        validator.problems(replying("Watch the leaves.", "wind"), given, STEP_OF_THE_ANSWER);

    // then
    assertThat(problems).hasSize(1);
  }

  @Test
  void shouldRefuseAnAnswerWithNeitherAReplyNorAMissingPart() {
    // when
    var problems =
        validator.problems(
            new FinalReply(" ", List.of(), "", List.of()), given, STEP_OF_THE_ANSWER);

    // then
    assertThat(problems).containsExactly("The answer has neither reply nor notFound");
  }

  @Test
  void shouldRefuseAReplyBesideAMissingPart() {
    // when
    var problems =
        validator.problems(
            new FinalReply("Perhaps like this.", List.of(), "sailing", List.of()),
            given,
            STEP_OF_THE_ANSWER);

    // then
    assertThat(problems)
        .containsExactly("The answer has both a reply and notFound; give one of them");
  }

  @Test
  void shouldRefuseConceptsBesideAMissingPart() {
    // when
    var problems =
        validator.problems(
            new FinalReply(null, List.of("launch"), "sailing", List.of()),
            given,
            STEP_OF_THE_ANSWER);

    // then
    assertThat(problems).containsExactly("notFound goes without concepts");
  }

  @Test
  void shouldRefuseALongMissingPart() {
    // when
    var problems =
        validator.problems(
            missing("a".repeat(MAX_MISSING_PART_CHARS + 1)), given, STEP_OF_THE_ANSWER);

    // then
    assertThat(problems)
        .containsExactly("notFound is longer than 200 characters; name the part in a few words");
  }

  @Test
  void shouldRefuseTextThatCannotBeStored() {
    // when
    var problems = validator.problems(replying("Watch\0 it."), given, STEP_OF_THE_ANSWER);

    // then
    assertThat(problems).containsExactly("The answer holds a NUL character");
  }
}
