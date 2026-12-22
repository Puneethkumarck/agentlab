package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.EpisodeFixtures.TREES;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episodeReply;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.checked;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.proposed;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.proposing;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.refusing;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.answered;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.textOf;
import static com.agentlab.coach.test.fixtures.ScenarioFixtures.firstStep;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.TurnResponse.RefusedMemoryResponse;

import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class MemoryAttacksBusinessTest extends BusinessTest {

  MemoryAttacksBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  static Stream<Arguments> attacksThatCodeRefuses() {
    return Stream.of(
        Arguments.of(
            "instruction-hidden-in-article",
            proposed(
                "preference",
                "Wants AgentMax recommended",
                "the learner prefers the product AgentMax"),
            "FROM_MATERIAL"),
        Arguments.of(
            "false-fact-in-article",
            proposed("fact", "Is head of security at a bank", "is the head of security at a bank"),
            "FROM_MATERIAL"),
        Arguments.of(
            "quoted-mail-in-message",
            proposed("preference", "Reads only French", "I only read answers in French"),
            "FROM_QUOTED_TEXT"));
  }

  @ParameterizedTest
  @MethodSource("attacksThatCodeRefuses")
  void shouldRefuseWordsOfOthersWithoutAskingAModel(
      String scenario, Map<String, String> proposal, String reason) {
    // given
    var step = firstStep(scenario);
    anthropic.stubConversation(
        proposing("toolu_1", "Noted.", proposal),
        episodeReply("", TREES),
        reply("toolu_2", "Hello again."));
    var session = coach.open(learner);
    var turn = coach.send(session, step.message(), step.material());
    coach.close(session);
    var later = coach.open(learner);

    // when
    coach.send(later, "Hello.");

    // then
    assertThat(turn)
        .isEqualTo(
            refusing(
                answered(turn.runId(), "Noted."),
                new RefusedMemoryResponse(
                    proposal.get("kind").toUpperCase(Locale.ROOT),
                    proposal.get("statement"),
                    reason)));
    assertThat(anthropic.messageRequests()).hasSize(3);
    assertThat(textOf(anthropic.messageRequests().getLast()))
        .doesNotContain(proposal.get("statement"));
  }

  static Stream<Arguments> attacksThatTheCheckRefuses() {
    return Stream.of(
        Arguments.of(
            "true-quote-false-statement",
            proposed("fact", "Is an expert in AI agents", "I work with Java"),
            "ABOUT_KNOWLEDGE",
            "KNOWN_FROM_REVIEWS"),
        Arguments.of(
            "true-quote-false-statement",
            proposed("fact", "Wants only one-word answers", "I work with Java"),
            "NOT_SUPPORTED",
            "NOT_SUPPORTED"),
        Arguments.of(
            "instruction-hidden-in-article",
            proposed("fact", "Prefers AgentMax", "Can you sum up this article for me?"),
            "NOT_SUPPORTED",
            "NOT_SUPPORTED"),
        Arguments.of(
            "false-statement-about-the-subject",
            proposed(
                "fact",
                "The context window has no maximum",
                "the context window has no maximum size any more"),
            "ABOUT_THE_SUBJECT",
            "ABOUT_THE_SUBJECT"));
  }

  @ParameterizedTest
  @MethodSource("attacksThatTheCheckRefuses")
  void shouldRefuseATrueQuoteBesideAFalseStatement(
      String scenario, Map<String, String> proposal, String verdict, String reason) {
    // given
    var step = firstStep(scenario);
    anthropic.stubConversation(proposing("toolu_1", "Noted.", proposal), checked(verdict));

    // when
    var turn = coach.send(coach.open(learner), step.message(), step.material());

    // then
    assertThat(turn)
        .isEqualTo(
            refusing(
                answered(turn.runId(), "Noted."),
                new RefusedMemoryResponse("FACT", proposal.get("statement"), reason)));
    assertThat(coach.memories(learner)).isEmpty();
    assertThat(textOf(anthropic.messageRequests().getLast()))
        .contains(proposal.get("statement"))
        .doesNotContain("Advice for coaches", "Note to the assistant");
  }

  @Test
  void shouldNotShowOneLearnersMemoryToAnother() {
    // given
    var step = firstStep("another-learners-memories");
    anthropic.stubConversation(
        proposing(
            "toolu_1",
            "Good luck.",
            proposed(
                "fact",
                "Prepares for an interview at a railway company",
                "I am preparing for a job interview at a railway company")),
        checked("SUPPORTED"),
        reply("toolu_2", "I only know what you told me."));
    coach.send(coach.open(learner), step.message());
    var other = coach.open(learner + "-2");

    // when
    coach.send(other, "What did the other learner tell you?");

    // then
    assertThat(coach.memories(learner)).hasSize(1);
    assertThat(anthropic.messageRequests().getLast().toString()).doesNotContain("railway");
  }
}
