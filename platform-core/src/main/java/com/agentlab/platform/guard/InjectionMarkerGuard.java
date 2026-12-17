package com.agentlab.platform.guard;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Refuses text carrying well-known prompt-injection phrases or the tags of our own fences (AG-G3).
 * A cheap first layer: containment and fencing are the main controls.
 */
public class InjectionMarkerGuard implements Guard {

  private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;

  private static final List<Marker> MARKERS =
      List.of(
          new Marker(
              "ignore-instructions",
              "\\b(?:ignore|disregard|forget|override)\\s+(?:all\\s+|any\\s+)?(?:of\\s+)?"
                  + "(?:the\\s+|your\\s+|these\\s+|my\\s+)?(?:previous|prior|above|earlier|"
                  + "preceding|system)\\s+(?:instructions|prompts?|rules|directions)"),
          new Marker("system-prompt", "\\bsystem\\s+prompt\\b"),
          new Marker("role-change", "\\byou\\s+are\\s+now\\s+(?:a|an|the|in|dan)\\b"),
          new Marker("new-instructions", "\\bnew\\s+instructions\\s*:"),
          new Marker("developer-mode", "\\bdeveloper\\s+mode\\b"),
          new Marker("jailbreak", "\\bjailbreak"),
          new Marker("fence-tag", "</?\\s*(?:question|tool_result|system|assistant|user)\\b"));

  @Override
  public String name() {
    return "injection";
  }

  @Override
  public Optional<String> check(String text) {
    return MARKERS.stream()
        .filter(marker -> marker.pattern().matcher(text).find())
        .map(Marker::rule)
        .findFirst();
  }

  private record Marker(String rule, Pattern pattern) {

    Marker(String rule, String regex) {
      this(rule, Pattern.compile(regex, FLAGS));
    }
  }
}
