package com.agentlab.repodesk.domain.exceptions;

public final class GitHubServerException extends InternalException {

  private GitHubServerException(String message, Throwable cause) {
    super(message, cause);
  }

  public static GitHubServerException of(String tool, Throwable cause) {
    return new GitHubServerException("GitHub's MCP server is unavailable for " + tool, cause);
  }
}
