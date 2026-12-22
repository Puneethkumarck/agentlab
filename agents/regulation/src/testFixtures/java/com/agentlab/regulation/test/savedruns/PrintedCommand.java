package com.agentlab.regulation.test.savedruns;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.util.List;

import com.agentlab.platform.test.postgres.TestDatabase;

public record PrintedCommand(TestDatabase database) {

  public String run(String... arguments) {
    var printed = new ByteArrayOutputStream();
    new SavedRunsCommand(
            SavedRunsCommand.database(database.url(), database.username(), database.password()),
            new PrintStream(printed, true, StandardCharsets.UTF_8),
            ZoneOffset.UTC)
        .run(List.of(arguments));
    return printed.toString(StandardCharsets.UTF_8);
  }

  public static String resultOf(String tool, String printed) {
    var start = "`" + tool + "` returned:\n\n";
    var from = printed.indexOf(start) + start.length();
    return printed.substring(from, printed.indexOf("\n\n## ", from));
  }
}
