package com.agentlab.repodesk.evals;

import com.agentlab.repodesk.test.eval.AnswerBars.Bar;
import com.agentlab.repodesk.test.eval.AnswerEval;
import com.agentlab.repodesk.test.eval.SavedRun;
import com.agentlab.repodesk.test.frozen.FrozenCopy;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
public final class RepodeskEval {

  private static final Path RUNS = Path.of("build/eval-runs");

  private RepodeskEval() {}

  public static void main(String[] args) {
    var frozen = FrozenCopy.load(FrozenCopy.EVALS);
    var eval = new AnswerEval(FrozenCopy.EVALS, frozen.copy().repository());
    var saved = args.length == 0 ? asked(eval, frozen) : new SavedRun(Path.of(args[0]));
    var missed = eval.grade(saved).stream().filter(bar -> !bar.met()).toList();
    log.info("The run is saved in {}", saved.folder());
    if (!missed.isEmpty()) {
      throw BarMissedException.of(missed);
    }
  }

  private static SavedRun asked(AnswerEval eval, FrozenCopy frozen) {
    var now = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString().replace(":", "");
    return eval.ask(
        frozen.withInventedIssues(FrozenCopy.EVALS), frozen.takenAt(), RUNS.resolve(now));
  }

  static final class BarMissedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private BarMissedException(String message) {
      super(message);
    }

    static BarMissedException of(List<Bar> missed) {
      return new BarMissedException(
          String.join(" | ", missed.stream().map(Bar::toString).toList()));
    }
  }
}
