package com.agentlab.repodesk.domain.exceptions;

import com.agentlab.repodesk.domain.repository.CappedText;

public final class GitHubClientException extends RuntimeException {

  private static final int MAX_REASON_CHARS = 500;

  private GitHubClientException(String message) {
    super(message);
  }

  public static GitHubClientException refused(String tool, String reason) {
    return new GitHubClientException(
        "GitHub refused " + tool + ": " + CappedText.of(reason, MAX_REASON_CHARS).text());
  }
}
