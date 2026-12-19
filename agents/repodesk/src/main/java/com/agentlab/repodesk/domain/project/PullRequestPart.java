package com.agentlab.repodesk.domain.project;

import static java.util.Locale.ROOT;

import com.agentlab.repodesk.domain.exceptions.InvalidToolArgumentException;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public enum PullRequestPart {
  GET,
  GET_FILES,
  GET_REVIEWS,
  GET_COMMENTS;

  public static List<String> methods() {
    return Arrays.stream(values()).map(PullRequestPart::method).toList();
  }

  static PullRequestPart of(@Nullable String method) {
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
