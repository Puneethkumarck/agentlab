package com.agentlab.repodesk.domain.exceptions;

public final class ProjectItemNotFoundException extends RuntimeException {

  private ProjectItemNotFoundException(String message) {
    super(message);
  }

  public static ProjectItemNotFoundException of(String item) {
    return new ProjectItemNotFoundException("The repository has no " + item);
  }
}
