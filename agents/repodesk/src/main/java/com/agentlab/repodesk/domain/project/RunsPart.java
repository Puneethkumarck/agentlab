package com.agentlab.repodesk.domain.project;

import static java.util.Locale.ROOT;

import com.agentlab.repodesk.domain.exceptions.InvalidToolArgumentException;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public enum RunsPart {
  LIST_WORKFLOW_RUNS,
  LIST_WORKFLOW_JOBS;

  public static List<String> methods() {
    return Arrays.stream(values()).map(RunsPart::method).toList();
  }

  static RunsPart of(@Nullable String method) {
    return Arrays.stream(values())
        .filter(part -> part.method().equals(Objects.requireNonNullElse(method, "")))
        .findFirst()
        .orElseThrow(() ->
            InvalidToolArgumentException.because(
                "The method is one of " + String.join(", ", methods())));
  }

  public String method() {
    return name().toLowerCase(ROOT);
  }
}
