package com.agentlab.repodesk.domain.exceptions;

import com.agentlab.repodesk.domain.repository.CappedText;

import lombok.Getter;

@Getter
public final class GitHubClientException extends RuntimeException {

  private static final int MAX_REASON_CHARS = 500;

  private final boolean accessDenied;

  private GitHubClientException(String tool, String reason, boolean accessDenied) {
    super("GitHub refused " + tool + ": " + CappedText.of(reason, MAX_REASON_CHARS).text());
    this.accessDenied = accessDenied;
  }

  public static GitHubClientException refused(String tool, String reason) {
    return new GitHubClientException(tool, reason, false);
  }

  public static GitHubClientException denied(String tool, String reason) {
    return new GitHubClientException(tool, reason, true);
  }
}
