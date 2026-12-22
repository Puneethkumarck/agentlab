package com.agentlab.regulation.evals;

import com.agentlab.regulation.test.savedruns.SavedRunsCommand;

import java.time.ZoneId;
import java.util.List;

public final class SavedRuns {

  private SavedRuns() {}

  public static void main(String[] args) {
    var database =
        SavedRunsCommand.database(
            "jdbc:postgresql://%s:%s/%s"
                .formatted(
                    setting("DATABASE_HOST", "localhost"),
                    setting("DATABASE_PORT", "5432"),
                    setting("DATABASE_NAME", "agentlab")),
            setting("DATABASE_USERNAME", "agentlab"),
            setting("DATABASE_PASSWORD", "agentlab"));
    try {
      new SavedRunsCommand(database, System.out, ZoneId.systemDefault()).run(List.of(args));
    } catch (IllegalArgumentException wrongUse) {
      System.err.println(wrongUse.getMessage());
      System.exit(1);
    }
  }

  private static String setting(String name, String otherwise) {
    return System.getenv().getOrDefault(name, otherwise);
  }
}
