package com.agentlab.platform.guard;

import java.util.Optional;

/** A cheap code check on untrusted text (AG-G3). */
public interface Guard {

  String name();

  /** The name of the rule the text breaks, or empty when it passes. */
  Optional<String> check(String text);
}
