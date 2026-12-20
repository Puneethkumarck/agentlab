package com.agentlab.platform.telemetry;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
final class ToolResults {

  static final String UNKNOWN = "unknown";

  private static final Pattern ERROR = Pattern.compile("\"code\"\\s*:\\s*\"AGL-[A-Z]+-\\d+\"");
  private static final Pattern UNKNOWN_TOOL =
      Pattern.compile("\"code\"\\s*:\\s*\"AGL-[A-Z]+-0106\"");

  static boolean isError(String result) {
    return ERROR.matcher(result).find();
  }

  static boolean isUnknownTool(@Nullable String result) {
    return result != null && UNKNOWN_TOOL.matcher(result).find();
  }
}
