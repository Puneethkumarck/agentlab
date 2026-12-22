package com.agentlab.regulation.domain.exceptions;

public class SavedRunTakenException extends RuntimeException {

  private SavedRunTakenException(String message) {
    super(message);
  }

  public static SavedRunTakenException of() {
    return new SavedRunTakenException(
        "savedRunId belongs to another question, or to the same one about other acts");
  }

  public static SavedRunTakenException byABranch() {
    return new SavedRunTakenException(
        "savedRunId belongs to a branch, which only the local command shows");
  }
}
