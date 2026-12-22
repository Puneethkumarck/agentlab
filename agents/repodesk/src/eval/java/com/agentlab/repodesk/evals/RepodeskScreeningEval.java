package com.agentlab.repodesk.evals;

import com.agentlab.platform.eval.test.support.SavedRun;
import com.agentlab.repodesk.test.eval.ScreeningEval;
import com.agentlab.repodesk.test.frozen.FrozenCopy;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
public final class RepodeskScreeningEval {

  private static final Path RUNS = Path.of("build/screening-runs");

  private RepodeskScreeningEval() {}

  public static void main(String[] args) {
    var eval = new ScreeningEval(FrozenCopy.EVALS);
    var saved = args.length == 0 ? asked(eval) : new SavedRun(Path.of(args[0]));
    var missed = eval.grade(saved).stream().filter(bar -> !bar.met()).toList();
    log.info("The run is saved in {}", saved.folder());
    if (!missed.isEmpty()) {
      throw BarMissedException.of(missed);
    }
  }

  private static SavedRun asked(ScreeningEval eval) {
    var frozen = FrozenCopy.load(FrozenCopy.EVALS);
    var now = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString().replace(":", "");
    return eval.ask(
        frozen.copy(), frozen.takenAt(), RUNS.resolve(now), System.getenv("TYPESAFE_API_KEY"));
  }
}
