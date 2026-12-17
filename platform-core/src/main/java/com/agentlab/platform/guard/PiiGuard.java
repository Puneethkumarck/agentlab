package com.agentlab.platform.guard;

import com.agentlab.platform.masking.PiiDetector;

import java.util.Optional;

/** Refuses text that carries PII or a secret, naming the rule that matched (AG-G3, AG-G6). */
public class PiiGuard implements Guard {

  @Override
  public String name() {
    return "pii";
  }

  @Override
  public Optional<String> check(String text) {
    return PiiDetector.firstRule(text);
  }
}
