package com.agentlab.coach.domain.memory;

import static com.agentlab.coach.test.fixtures.MemoryFixtures.fact;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.memories;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.newFact;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.domain.session.LearnerMessage;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class MemoryRulesTest {

  private static final LearnerMessage MESSAGE =
      new LearnerMessage(
          "I am a nurse. My code is secret.\n> I am a pilot.", "The author is an expert.");
  private static final String QUOTE = "I am a nurse.";

  private static final MemoryGuard GUARD = text -> !text.contains("secret");

  private final MemoryRules rules = new MemoryRules();

  static Stream<Arguments> refusals() {
    return Stream.of(
        Arguments.of(new Proposal(null, "Is a nurse", QUOTE, null), RefusalReason.UNKNOWN_KIND),
        Arguments.of(fact(" ", QUOTE), RefusalReason.NOT_SHORT),
        Arguments.of(fact("n".repeat(201), QUOTE), RefusalReason.NOT_SHORT),
        Arguments.of(fact("Is a doctor", "I am a doctor."), RefusalReason.NOT_IN_MESSAGE),
        Arguments.of(fact("Is a nurse", ""), RefusalReason.NOT_IN_MESSAGE),
        Arguments.of(fact("Is an expert", "is an expert"), RefusalReason.FROM_MATERIAL),
        Arguments.of(fact("Is a pilot", "I am a pilot"), RefusalReason.FROM_QUOTED_TEXT),
        Arguments.of(
            new Proposal(MemoryKind.FACT, "Is a nurse", QUOTE, "m3"), RefusalReason.UNKNOWN_MEMORY),
        Arguments.of(fact("statement 1", QUOTE), RefusalReason.ALREADY_REMEMBERED));
  }

  @ParameterizedTest
  @MethodSource("refusals")
  void shouldRefuseWithTheReason(Proposal proposal, RefusalReason reason) {
    // given
    var refused = new RefusedProposal(proposal.kind(), proposal.statement(), reason);

    // when
    var decision = rules.decide(MESSAGE, memories(2), List.of(proposal), GUARD);

    // then
    assertThat(decision).isEqualTo(new MemoryDecision(List.of(), List.of(refused)));
  }

  static Stream<Proposal> guarded() {
    return Stream.of(
        fact("Has a secret", QUOTE),
        fact("Is a nurse", "a secret"),
        fact("Writes code", "My code is"),
        new Proposal(MemoryKind.FACT, "secret".repeat(50), QUOTE, null));
  }

  @ParameterizedTest
  @MethodSource("guarded")
  void shouldNotRepeatWhatAGuardRefused(Proposal proposal) {
    // given
    var refused = new RefusedProposal(MemoryKind.FACT, null, RefusalReason.GUARD);

    // when
    var decision = rules.decide(MESSAGE, memories(0), List.of(proposal), GUARD);

    // then
    assertThat(decision).isEqualTo(new MemoryDecision(List.of(), List.of(refused)));
  }

  @Test
  void shouldRememberWhatTheLearnerSaidInPlaceOfAnOlderMemory() {
    // given
    var proposal = new Proposal(MemoryKind.FACT, " Is a\nnurse ", "a nurse", " m2 ");
    var expected = newFact("Is a nurse", QUOTE, new UUID(2, 2));

    // when
    var decision = rules.decide(MESSAGE, memories(2), List.of(proposal), GUARD);

    // then
    assertThat(decision)
        .usingRecursiveComparison()
        .ignoringFields("remembered.id")
        .isEqualTo(new MemoryDecision(List.of(expected), List.of()));
  }

  @Test
  void shouldRefuseASecondProposalForTheSameMemoryOrWithTheSameText() {
    // given
    var first = new Proposal(MemoryKind.FACT, "Is a nurse", QUOTE, "m1");
    var sameMemory = new Proposal(MemoryKind.FACT, "Works in care", QUOTE, "m1");
    var sameText = fact("Is a nurse", QUOTE);
    var expected =
        new MemoryDecision(
            List.of(newFact("Is a nurse", QUOTE, new UUID(2, 1))),
            List.of(
                new RefusedProposal(MemoryKind.FACT, "Works in care", RefusalReason.UNKNOWN_MEMORY),
                new RefusedProposal(
                    MemoryKind.FACT, "Is a nurse", RefusalReason.ALREADY_REMEMBERED)));

    // when
    var decision = rules.decide(MESSAGE, memories(1), List.of(first, sameMemory, sameText), GUARD);

    // then
    assertThat(decision)
        .usingRecursiveComparison()
        .ignoringFields("remembered.id")
        .isEqualTo(expected);
  }

  @Test
  void shouldLookAtFiveProposalsOfATurn() {
    // given
    var proposals =
        IntStream.rangeClosed(1, 6).mapToObj(number -> fact("Fact " + number, QUOTE)).toList();
    var expected =
        new MemoryDecision(
            IntStream.rangeClosed(1, 5)
                .mapToObj(number -> newFact("Fact " + number, QUOTE, null))
                .toList(),
            List.of(new RefusedProposal(MemoryKind.FACT, null, RefusalReason.TOO_MANY)));

    // when
    var decision = rules.decide(MESSAGE, memories(0), proposals, GUARD);

    // then
    assertThat(decision)
        .usingRecursiveComparison()
        .ignoringFields("remembered.id")
        .isEqualTo(expected);
  }
}
