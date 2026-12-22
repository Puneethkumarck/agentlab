package com.agentlab.regulation.infrastructure.db.run;

public record SavedRun(String id, String questionHash, String versions) {

  public boolean asksTheSameAs(SavedRun other) {
    return questionHash.equals(other.questionHash);
  }

  public boolean hasTheVersionsOf(SavedRun other) {
    return versions.equals(other.versions);
  }
}
