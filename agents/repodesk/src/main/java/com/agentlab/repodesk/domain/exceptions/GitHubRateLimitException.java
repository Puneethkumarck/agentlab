package com.agentlab.repodesk.domain.exceptions;

public final class GitHubRateLimitException extends RuntimeException {

  private static final int MAX_REASON_CHARS = 500;

  private GitHubRateLimitException(String message) {
    super(message);
  }

  public static GitHubRateLimitException of(String tool, String reason) {
    var end = reason.substring(Math.max(0, reason.length() - MAX_REASON_CHARS));
    return new GitHubRateLimitException("GitHub limits the rate of %s: %s".formatted(tool, end));
  }
}
