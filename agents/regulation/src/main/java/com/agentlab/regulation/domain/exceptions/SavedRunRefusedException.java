package com.agentlab.regulation.domain.exceptions;

public class SavedRunRefusedException extends RuntimeException {

  private SavedRunRefusedException(String message) {
    super(message);
  }

  public static SavedRunRefusedException variantSavesNoRuns() {
    return new SavedRunRefusedException(
        "savedRunId cannot be used: the variant in use saves no runs");
  }

  public static SavedRunRefusedException ofAnotherQuestion() {
    return new SavedRunRefusedException(
        "savedRunId belongs to another question, or to the same one about other acts");
  }
}
