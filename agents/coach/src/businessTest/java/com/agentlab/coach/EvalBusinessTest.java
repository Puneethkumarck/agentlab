package com.agentlab.coach;

import com.agentlab.coach.test.config.TestProperties;
import com.agentlab.coach.test.eval.CoachReport;
import com.agentlab.coach.test.eval.EvalArguments;
import com.agentlab.coach.test.eval.ScenarioEval;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

abstract class EvalBusinessTest {

  protected static final Path KITES = Path.of("src/testFixtures/course/kites.yaml");

  private static final Path RESOURCES = Path.of("src/businessTest/resources");

  protected final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());

  @TempDir protected Path evals;
  @TempDir protected Path run;

  @BeforeEach
  void forgetEarlierModelCalls() {
    SharedWireMock.server().resetAll();
  }

  protected void copyFiles(String folder) throws IOException {
    for (var file : List.of("scenarios.yaml", "graded-answers.yaml")) {
      Files.copy(RESOURCES.resolve(folder).resolve(file), evals.resolve(file));
    }
  }

  protected Optional<CoachReport> play(String... only) {
    return play(List.of(only), Stream.empty());
  }

  protected Optional<CoachReport> playWith(String setting) {
    return play(List.of(), Stream.of(setting));
  }

  private Optional<CoachReport> play(List<String> only, Stream<String> more) {
    var settings =
        Stream.of(
                Stream.of(TestProperties.modelArguments()),
                Stream.of(
                    "--coach.turn.compaction.turns-kept=1",
                    "--management.tracing.export.enabled=false"),
                more)
            .flatMap(Function.identity())
            .toArray(String[]::new);
    return new ScenarioEval(evals, KITES).run(new EvalArguments(run, only, true), settings);
  }
}
