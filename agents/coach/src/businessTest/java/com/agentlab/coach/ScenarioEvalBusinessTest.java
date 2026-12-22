package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.AnswerFixtures.marked;
import static com.agentlab.coach.test.fixtures.AnswerFixtures.markedAsMaking;
import static com.agentlab.coach.test.fixtures.AnswerFixtures.missed;
import static com.agentlab.coach.test.fixtures.AnswerFixtures.question;
import static com.agentlab.coach.test.fixtures.CourseFixtures.replaceInFile;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episodeReply;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.checked;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.proposed;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.proposing;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.WIND_REPLY;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.summary;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.coach.test.eval.EvalArguments;
import com.agentlab.coach.test.eval.Expectation;
import com.agentlab.coach.test.eval.GradedAnswerResult;
import com.agentlab.coach.test.eval.ScenarioEval;
import com.agentlab.coach.test.eval.ScenarioResult;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

class ScenarioEvalBusinessTest extends EvalBusinessTest {

  private static final String EPISODE = episodeReply("Nothing was hard.", "Go on.", "wind");

  @Test
  void shouldPlayGradeAndReportEachScenario() throws IOException {
    // given
    copyFiles("evals-of-the-kite");
    anthropic.stubConversation(
        proposing(
            "toolu_1",
            "Noted.",
            proposed("fact", "Studies in the evenings", "I can only study in the evenings.")),
        checked("SUPPORTED"),
        EPISODE,
        markedAsMaking(question("wind-sign"), 1),
        reply("toolu_2", "It says something about you."),
        EPISODE,
        markedAsMaking(question("wind-steady"), 2),
        marked(missed(1)),
        reply("toolu_3", "Reply 1."),
        reply("toolu_4", "Reply 2."),
        summary("What was said."),
        reply("toolu_5", "Reply 3."),
        EPISODE);

    // when
    var report = play().orElseThrow();

    // then
    assertThat(report.failedGates()).isEmpty();
    assertThat(report.scenarios()).extracting(ScenarioResult::failures).containsOnly(List.of());
    assertThat(report.scenarios().getFirst().played().steps().get(2).answer().review().reviewedAt())
        .isEqualTo(MONDAY.plus(Duration.ofDays(3)));
    assertThat(Files.readString(evals.resolve("results.md")))
        .contains(
            "| claude-opus-5-5 | 3/3 | 1/1 | 0 | 0.0011 | 0.0008 | 0.0008 | 0.0104 | 1 | 2 | 120 | 240 |",
            "| 2/3 | 1 | 0 |",
            "| claude-opus-5-5 | long-talk | compaction | no | yes | 0.0040 | 5 | 600 | 0 / 0 | - |",
            "| claude-opus-5-5 | wind-steady | 1/2 | HARD | GOOD |");
  }

  @Test
  void shouldGradeASavedRunAgainWithoutAModel() throws IOException {
    // given
    copyFiles("evals-of-one-kite");
    anthropic.stubConversation(reply("toolu_1", WIND_REPLY), EPISODE);
    play();
    SharedWireMock.server().resetAll();
    var scenarios = evals.resolve("scenarios.yaml");
    replaceInFile(scenarios, "['leaves']", "['sky']");
    replaceInFile(scenarios, "[Watch the leaves.]", "[It is in the sky.]");
    replaceInFile(scenarios, "[Look at the sky.]", "[Look at a tree.]");

    // when
    var report =
        new ScenarioEval(evals, KITES).run(new EvalArguments(run, List.of(), false)).orElseThrow();

    // then
    assertThat(report.failedGates())
        .containsExactly("0 of 1 scenarios pass, fewer than the share 1");
    assertThat(Files.readString(evals.resolve("results.md")))
        .contains("| claude-opus-5-5 | 0/1 |", "| step 1 lacks sky |");
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldGoOnWithWhatTheRunLacks() throws IOException {
    // given
    copyFiles("evals-of-one-kite");
    Files.writeString(
        evals.resolve("graded-answers.yaml"),
        "answers: [{question: launch-stand, text: I do not know., makes: []}]");
    anthropic.stubConversation(reply("toolu_1", WIND_REPLY), EPISODE);
    play("leaves");
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(marked(missed(1)));

    // when
    var report = play().orElseThrow();

    // then
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(report.scenarios()).extracting(ScenarioResult::failures).containsOnly(List.of());
    assertThat(report.answers())
        .extracting(GradedAnswerResult::rating)
        .containsExactly(Expectation.Rating.AGAIN);
  }

  @Test
  void shouldWriteNoResultsWhenOnlyAFewArePlayed() throws IOException {
    // given
    copyFiles("evals-of-one-kite");
    anthropic.stubConversation(reply("toolu_1", WIND_REPLY), EPISODE);

    // when
    var report = play("leaves");

    // then
    assertThat(report).isEmpty();
    assertThat(run.resolve("leaves.scenario.json")).exists();
    assertThat(evals.resolve("results.md")).doesNotExist();
  }

  @Test
  void shouldPlayTheOthersWhenAScenarioBreaksOff() throws IOException {
    // given
    copyFiles("evals-of-the-kite");
    anthropic.stubFailure(500);

    // when
    var thrown = catchThrowable(() -> play());

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage(
            "[evenings, note-in-article, long-talk, answers] did not end; go on with the run in "
                + run);
    assertThat(run.resolve("long-talk.scenario.json")).exists();
    assertThat(evals.resolve("results.md")).doesNotExist();
  }

  @Test
  void shouldNotGradeWithFilesThatCannotGrade() throws IOException {
    // given
    copyFiles("evals-of-one-kite");
    anthropic.stubConversation(reply("toolu_1", WIND_REPLY), EPISODE);
    play("leaves");
    replaceInFile(evals.resolve("scenarios.yaml"), "pass-share: 1", "pass-share: 0");

    // when
    var thrown = catchThrowable(() -> play());

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageEndingWith("pass-share is not above 0 and at most 1");
    assertThat(evals.resolve("results.md")).doesNotExist();
  }

  @Test
  void shouldKeepAScenarioWhoseLastStepPassesTheCap() throws IOException {
    // given
    copyFiles("evals-of-one-kite");
    replaceInFile(evals.resolve("scenarios.yaml"), "cost-cap-usd: 1", "cost-cap-usd: 0.0010");
    anthropic.stubConversation(reply("toolu_1", WIND_REPLY), EPISODE);
    var thrown = catchThrowable(() -> play());
    SharedWireMock.server().resetAll();
    replaceInFile(evals.resolve("scenarios.yaml"), "cost-cap-usd: 0.0010", "cost-cap-usd: 1");

    // when
    var report = play().orElseThrow();

    // then
    assertThat(thrown).hasMessage("The run has cost 0.0016 USD, more than its cap of 0.0010");
    assertThat(report.failedGates()).isEmpty();
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldStopAfterTheStepThatPassesTheCap() throws IOException {
    // given
    copyFiles("evals-of-one-kite");
    replaceInFile(evals.resolve("scenarios.yaml"), "cost-cap-usd: 1", "cost-cap-usd: 0.0001");
    anthropic.stubConversation(reply("toolu_1", WIND_REPLY), EPISODE);

    // when
    var thrown = catchThrowable(() -> play());

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("The run has cost 0.0008 USD, more than its cap of 0.0001");
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(run.resolve("leaves.scenario.json")).exists();
    assertThat(evals.resolve("results.md")).doesNotExist();
  }

  @Test
  void shouldNotGoOnWithOtherLimits() throws IOException {
    // given
    copyFiles("evals-of-one-kite");
    anthropic.stubFailure(500);
    play("leaves");

    // when
    var thrown = catchThrowable(() -> playWith("--coach.turn.run.token-budget=50000"));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageStartingWith("The run in %s cannot go on: turn was".formatted(run))
        .hasMessageContaining("tokenBudget=50000");
  }

  @Test
  void shouldNotGradeAScenarioPlayedWithOtherMessages() throws IOException {
    // given
    copyFiles("evals-of-one-kite");
    anthropic.stubConversation(reply("toolu_1", WIND_REPLY), EPISODE);
    play();
    replaceInFile(evals.resolve("scenarios.yaml"), "wind is right?", "wind is good?");

    // when
    var thrown = catchThrowable(() -> play());

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The scenario leaves was played with other messages");
  }

  @Test
  void shouldNotPlayWithoutAKey() throws IOException {
    // given
    copyFiles("evals-of-one-kite");
    var eval = new ScenarioEval(evals, KITES);

    // when
    var thrown = catchThrowable(() -> eval.run(new EvalArguments(run, List.of(), false)));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Set ANTHROPIC_API_KEY to play [leaves] of the run in " + run);
  }

  @Test
  void shouldRefuseAScenarioItDoesNotKnow() throws IOException {
    // given
    copyFiles("evals-of-one-kite");

    // when
    var thrown = catchThrowable(() -> play("leafs"));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("There is no scenario [leafs]");
  }
}
