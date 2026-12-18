package com.agentlab.platform.tool;

import java.util.Locale;
import java.util.regex.Pattern;

public record ToolErrorCodes(String prefix) {

  private static final Pattern PREFIX = Pattern.compile("[A-Z]+");

  public ToolErrorCodes {
    if (prefix == null || !PREFIX.matcher(prefix).matches()) {
      throw new IllegalArgumentException(
          "Tool error code prefix must be capital letters: " + prefix);
    }
  }

  public String invalidArgument() {
    return code(101);
  }

  public String notFound() {
    return code(102);
  }

  public String sourceUnavailable() {
    return code(103);
  }

  public String sourceRejected() {
    return code(104);
  }

  public String unusableResponse() {
    return code(105);
  }

  public String unknownTool() {
    return code(106);
  }

  public String failed() {
    return code(107);
  }

  public String code(int number) {
    if (number < 101 || number > 199) {
      throw new IllegalArgumentException("Tool error code number out of range: " + number);
    }
    return String.format(Locale.ROOT, "AGL-%s-%04d", prefix, number);
  }
}
