package com.agentlab.repodesk.domain.exceptions;

public final class GitHubResponseException extends RuntimeException {

  private GitHubResponseException(String message) {
    super(message);
  }

  public static GitHubResponseException unexpected(String tool, String problem) {
    return new GitHubResponseException("Unexpected result of " + tool + ": " + problem);
  }
}
