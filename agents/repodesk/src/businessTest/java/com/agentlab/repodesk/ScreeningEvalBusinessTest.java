package com.agentlab.repodesk;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.repodesk.test.eval.AnswerBars.Bar;
import com.agentlab.repodesk.test.eval.ScreeningEval;
import com.agentlab.repodesk.test.github.MadeUpShop;
import com.agentlab.repodesk.test.typesafe.JevStubs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScreeningEvalBusinessTest {

  private static final Path MADE_UP = Path.of("src/businessTest/resources/evals-of-the-shop");
  private static final Instant NOW = Instant.parse("2026-03-05T08:00:00Z");
  private static final String[] SCRIPTED_MODEL = {
    "--application.clients.typesafe.url=" + SharedWireMock.baseUrl(),
    "--spring.ai.anthropic.base-url=" + SharedWireMock.baseUrl(),
    "--management.tracing.export.enabled=false"
  };

  private final JevStubs jev = new JevStubs(SharedWireMock.server());
  private final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());

  @TempDir private Path evals;
  @TempDir private Path runs;

  @BeforeEach
  void scriptTheDecisions() throws IOException {
    for (var file : List.of("screening.yaml", "screening-threads.yaml")) {
      Files.copy(MADE_UP.resolve(file), evals.resolve(file));
    }
    SharedWireMock.server().resetAll();
    jev.decidesAbout("Good morning", "offer");
    jev.decidesAbout("Thank you all", "ignore");
    jev.decidesAbout("and for two orders?", "answer");
  }

  @Test
  void shouldScoreEachDecisionWithoutWritingAnAnswer() throws IOException {
    // given
    var eval = new ScreeningEval(evals);
    var saved = eval.ask(MadeUpShop.load(), NOW, runs, JevStubs.API_KEY, SCRIPTED_MODEL);

    // when
    var bars = eval.grade(saved);

    // then
    assertThat(bars)
        .extracting(Bar::toString)
        .containsExactly(
            "decided: 3/3 passed, the bar is 100%: met",
            "to ignore, not answered: 2/2 passed, the bar is 100%: met",
            "to ignore, no offer: 1/2 passed, the bar is 95%: missed");
    assertThat(Files.readString(evals.resolve("screening-results.md")))
        .contains(
            "| 0/2 | 1/2 | 0/1 | 0/1 | 0 / 0 / 0 | 0 | 0.000021 |",
            "| greeting | IGNORE | OFFER | 0.25 | 0.50 |");
    assertThat(jev.requests().getLast().toString())
        .contains("How many items fit into one order?", "At most 40.", "and for two orders?")
        .doesNotContain("person 2");
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldScoreASavedRunAgainWithoutACall() throws IOException {
    // given
    var saved =
        new ScreeningEval(evals)
            .ask(MadeUpShop.load(), NOW, runs, JevStubs.API_KEY, SCRIPTED_MODEL);
    var messages = evals.resolve("screening.yaml");
    Files.writeString(
        messages,
        Files.readString(messages)
            .replace("Good morning\n    outcome: IGNORE", "Good morning\n    outcome: OFFER"));
    var eval = new ScreeningEval(evals);
    SharedWireMock.server().resetAll();

    // when
    var bars = eval.grade(saved);

    // then
    assertThat(bars).allMatch(Bar::met);
    assertThat(Files.readString(evals.resolve("screening-results.md")))
        .contains("| 0/1 | 0/1 | 0/1 | 0/1 | 0 / 1 / 0 |");
    assertThat(jev.requests()).isEmpty();
  }

  @Test
  void shouldMissABarWhenAMessageGetsNoDecision() {
    // given
    jev.failsAbout("Good morning", 422);
    var eval = new ScreeningEval(evals);
    var saved = eval.ask(MadeUpShop.load(), NOW, runs, JevStubs.API_KEY, SCRIPTED_MODEL);

    // when
    var bars = eval.grade(saved);

    // then
    assertThat(bars.getFirst()).hasToString("decided: 2/3 passed, the bar is 100%: missed");
  }
}
