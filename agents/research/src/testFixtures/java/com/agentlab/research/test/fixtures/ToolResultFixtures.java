package com.agentlab.research.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

@NoArgsConstructor(access = PRIVATE)
public final class ToolResultFixtures {

  private static final Pattern FENCE =
      Pattern.compile(
          "\\A<tool_result name=\"[^\"]*\">\\n(.*)\\n</tool_result>\\z", Pattern.DOTALL);

  public static String unfenced(String fenced) {
    var matcher = FENCE.matcher(fenced);
    if (!matcher.matches()) {
      throw new IllegalArgumentException("Not a fenced tool result: " + fenced);
    }
    return matcher.group(1).replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
  }
}
