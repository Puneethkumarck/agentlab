package com.agentlab.platform.run;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public record ApiErrorCodes(String prefix) {

  private static final Pattern PREFIX = Pattern.compile("[A-Z]+");

  public ApiErrorCodes {
    if (prefix == null || !PREFIX.matcher(prefix).matches()) {
      throw new IllegalArgumentException(
          "API error code prefix must be capital letters: " + prefix);
    }
  }

  public String invalidAnswer() {
    return format(1);
  }

  public String modelUnavailable() {
    return format(2);
  }

  public String invalidRequest() {
    return format(3);
  }

  public String internalError() {
    return format(4);
  }

  public Optional<String> of(RunOutcome outcome) {
    return switch (outcome) {
      case ANSWERED -> Optional.empty();
      case INVALID_ANSWER -> Optional.of(invalidAnswer());
      case NOT_FOUND -> Optional.of(format(5));
      case STEP_LIMIT -> Optional.of(format(6));
      case BUDGET_EXHAUSTED -> Optional.of(format(7));
      case TIMEOUT -> Optional.of(format(8));
      case STAGNATED -> Optional.of(format(9));
      case GUARD_TRIPPED -> Optional.of(format(10));
      case MODEL_REFUSED -> Optional.of(format(11));
    };
  }

  public String code(int number) {
    if (number < 200 || number > 9999) {
      throw new IllegalArgumentException(
          "Agent error code number must be 200 to 9999 (1-99 are shared, 101-199 are tool errors): "
              + number);
    }
    return format(number);
  }

  private String format(int number) {
    return String.format(Locale.ROOT, "AGL-%s-%04d", prefix, number);
  }
}
