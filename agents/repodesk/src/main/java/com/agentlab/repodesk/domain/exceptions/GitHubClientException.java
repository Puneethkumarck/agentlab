package com.agentlab.repodesk.domain.exceptions;

public final class GitHubClientException extends RuntimeException {

  private GitHubClientException(String message) {
    super(message);
  }

  public static GitHubClientException refused(String tool, String reason) {
    return new GitHubClientException("GitHub refused " + tool + ": " + reason);
  }
}
