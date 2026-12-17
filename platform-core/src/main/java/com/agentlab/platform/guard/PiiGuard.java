package com.agentlab.platform.guard;

import com.agentlab.platform.masking.PiiDetector;

import java.util.Optional;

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
