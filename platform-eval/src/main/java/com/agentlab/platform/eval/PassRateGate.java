package com.agentlab.platform.eval;

import java.util.Locale;

public final class PassRateGate {

  private PassRateGate() {}

  public static Verdict check(EvalDataset dataset, EvalReport report) {
    var gate = dataset.gate();
    var rate = percent(report.passRate(), 1);
    var threshold = percent(dataset.threshold(), 0);
    var combination =
        "%s with the %s loop".formatted(gate.model(), gate.loop().toLowerCase(Locale.ROOT));
    if (!gate.appliesTo(report.model(), report.loop())) {
      return new Verdict(
          true, "Pass rate %s reported only: the gate applies to %s".formatted(rate, combination));
    }
    if (report.passRate() < dataset.threshold()) {
      return new Verdict(
          false,
          "Pass rate %s is below the threshold %s for %s".formatted(rate, threshold, combination));
    }
    return new Verdict(
        true, "Pass rate %s meets the threshold %s for %s".formatted(rate, threshold, combination));
  }

  private static String percent(double rate, int decimals) {
    return String.format(Locale.ROOT, "%." + decimals + "f%%", rate * 100);
  }

  public record Verdict(boolean passed, String message) {}
}
