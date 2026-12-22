package com.agentlab.coach.domain.memory;

import static com.agentlab.coach.test.fixtures.MemoryFixtures.newFact;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class MemoryDecisionTest {

  private static final NewMemory NURSE = newFact("Is a nurse", "I am a nurse.", null);
  private static final NewMemory EXPERT = newFact("Is an expert", "I am a nurse.", null);
  private static final NewMemory MASTER = newFact("Knows agents", "I am a nurse.", null);
  private static final NewMemory SUBJECT = newFact("Agents are loops", "I am a nurse.", null);
  private static final RefusedProposal BY_CODE =
      new RefusedProposal(MemoryKind.FACT, null, RefusalReason.GUARD);

  @Test
  void shouldKeepOnlyWhatItsQuoteSupports() {
    // given
    var decision = new MemoryDecision(List.of(EXPERT, NURSE, MASTER, SUBJECT), List.of(BY_CODE));
    var expected =
        new MemoryDecision(
            List.of(NURSE),
            List.of(
                BY_CODE,
                new RefusedProposal(MemoryKind.FACT, "Is an expert", RefusalReason.NOT_SUPPORTED),
                new RefusedProposal(
                    MemoryKind.FACT, "Knows agents", RefusalReason.KNOWN_FROM_REVIEWS),
                new RefusedProposal(
                    MemoryKind.FACT, "Agents are loops", RefusalReason.ABOUT_THE_SUBJECT)));

    // when
    var checked =
        decision.checked(
            List.of(
                MemoryVerdict.NOT_SUPPORTED,
                MemoryVerdict.SUPPORTED,
                MemoryVerdict.ABOUT_KNOWLEDGE,
                MemoryVerdict.ABOUT_THE_SUBJECT));

    // then
    assertThat(checked).isEqualTo(expected);
  }

  @Test
  void shouldKeepNothingWithoutACheck() {
    // given
    var decision = new MemoryDecision(List.of(NURSE), List.of(BY_CODE));
    var expected =
        new MemoryDecision(
            List.of(),
            List.of(
                BY_CODE,
                new RefusedProposal(MemoryKind.FACT, "Is a nurse", RefusalReason.NOT_CHECKED)));

    // when
    var unchecked = decision.unchecked();

    // then
    assertThat(unchecked).isEqualTo(expected);
  }

  @Test
  void shouldNotGuessWhichMemoryAVerdictIsFor() {
    // given
    var decision = new MemoryDecision(List.of(NURSE, EXPERT), List.of());

    // when / then
    assertThatThrownBy(() -> decision.checked(List.of(MemoryVerdict.SUPPORTED)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("1 verdicts for 2 memories");
  }

  static Stream<Arguments> clashes() {
    var replacing = newFact("Works in care", "I am a nurse.", new UUID(2, 1));
    var other = newFact("Works at night", "I am a nurse.", new UUID(2, 1));
    var sameText = newFact("is a NURSE", "I am a nurse.", null);
    return Stream.of(
        Arguments.of(NURSE, sameText, RefusalReason.ALREADY_REMEMBERED),
        Arguments.of(replacing, other, RefusalReason.UNKNOWN_MEMORY));
  }

  @ParameterizedTest
  @MethodSource("clashes")
  void shouldRefuseWhatClashesWithAnEarlierSupportedMemory(
      NewMemory first, NewMemory second, RefusalReason reason) {
    // given
    var decision = new MemoryDecision(List.of(first, second), List.of());
    var refused = new RefusedProposal(MemoryKind.FACT, second.statement(), reason);

    // when
    var checked = decision.checked(List.of(MemoryVerdict.SUPPORTED, MemoryVerdict.SUPPORTED));

    // then
    assertThat(checked).isEqualTo(new MemoryDecision(List.of(first), List.of(refused)));
  }

  @ParameterizedTest
  @MethodSource("clashes")
  void shouldKeepTheSecondWhenTheFirstIsNotSupported(NewMemory first, NewMemory second) {
    // given
    var decision = new MemoryDecision(List.of(first, second), List.of());
    var refused =
        new RefusedProposal(MemoryKind.FACT, first.statement(), RefusalReason.NOT_SUPPORTED);

    // when
    var checked = decision.checked(List.of(MemoryVerdict.NOT_SUPPORTED, MemoryVerdict.SUPPORTED));

    // then
    assertThat(checked).isEqualTo(new MemoryDecision(List.of(second), List.of(refused)));
  }
}
