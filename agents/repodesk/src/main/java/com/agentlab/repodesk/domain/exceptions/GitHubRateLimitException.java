package com.agentlab.repodesk.domain.exceptions;

import com.agentlab.repodesk.domain.repository.CappedText;

public final class GitHubRateLimitException extends RuntimeException {

  private static final int MAX_REASON_CHARS = 500;

  private GitHubRateLimitException(String message) {
    super(message);
  }

  public static GitHubRateLimitException of(String tool, String reason) {
    return new GitHubRateLimitException(
        "GitHub limits the rate of %s: %s"
            .formatted(tool, CappedText.of(reason, MAX_REASON_CHARS).text()));
  }
}
