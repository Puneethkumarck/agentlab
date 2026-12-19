package com.agentlab.repodesk.domain.exceptions;

import com.agentlab.repodesk.domain.repository.RepositoryName;

public final class OutsideRepositoryException extends RuntimeException {

  private OutsideRepositoryException(String message) {
    super(message);
  }

  public static OutsideRepositoryException onlyMainOf(RepositoryName repository) {
    return new OutsideRepositoryException("Only " + repository + " can be read, and only on main");
  }
}
