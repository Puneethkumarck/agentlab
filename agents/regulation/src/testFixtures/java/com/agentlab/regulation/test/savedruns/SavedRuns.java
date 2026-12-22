package com.agentlab.regulation.test.savedruns;

import com.agentlab.regulation.RegulationApplication;

import java.time.ZoneId;
import java.util.List;

import org.springframework.boot.Banner;
import org.springframework.boot.builder.SpringApplicationBuilder;

public final class SavedRuns {

  private SavedRuns() {}

  public static void main(String[] args) throws Exception {
    var database =
        SavedRunsCommand.database(
            "jdbc:postgresql://%s:%s/%s"
                .formatted(
                    setting("DATABASE_HOST", "localhost"),
                    setting("DATABASE_PORT", "5432"),
                    setting("DATABASE_NAME", "agentlab")),
            setting("DATABASE_USERNAME", "agentlab"),
            setting("DATABASE_PASSWORD", "agentlab"));
    var agent =
        new BranchingAgent(
            !setting("ANTHROPIC_API_KEY", "").isBlank(),
            settings ->
                new SpringApplicationBuilder(RegulationApplication.class)
                    .bannerMode(Banner.Mode.OFF)
                    .run(settings.toArray(String[]::new)));
    try {
      new SavedRunsCommand(database, System.out, ZoneId.systemDefault(), agent).run(List.of(args));
    } catch (IllegalArgumentException wrongUse) {
      System.err.println(wrongUse.getMessage());
      System.exit(1);
    }
  }

  private static String setting(String name, String otherwise) {
    return System.getenv().getOrDefault(name, otherwise);
  }
}
