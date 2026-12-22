package com.agentlab.regulation.test.savedruns;

import com.agentlab.platform.test.postgres.TestDatabase;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

public record PrintedCommand(TestDatabase database) {

  public String run(String... arguments) throws Exception {
    var printed = new ByteArrayOutputStream();
    new SavedRunsCommand(
            SavedRunsCommand.database(database.url(), database.username(), database.password()),
            new PrintStream(printed, true, StandardCharsets.UTF_8),
            ZoneOffset.UTC)
        .run(List.of(arguments));
    return printed.toString(StandardCharsets.UTF_8);
  }

  public Program asProgram(String... arguments) throws Exception {
    var command =
        Stream.concat(
                Stream.of(
                    Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                    "-cp",
                    System.getProperty("java.class.path"),
                    SavedRuns.class.getName()),
                Stream.of(arguments))
            .toList();
    var builder = new ProcessBuilder(command);
    var printed = Files.createTempFile("saved-runs", ".out");
    var complained = Files.createTempFile("saved-runs", ".err");
    builder.redirectOutput(printed.toFile()).redirectError(complained.toFile());
    var settings = builder.environment();
    settings.remove("ANTHROPIC_API_KEY");
    settings.put("DATABASE_HOST", database.host());
    settings.put("DATABASE_PORT", Integer.toString(database.port()));
    settings.put("DATABASE_NAME", database.name());
    settings.put("DATABASE_USERNAME", database.username());
    settings.put("DATABASE_PASSWORD", database.password());
    settings.put("TZ", "UTC");
    var process = builder.start();
    if (!process.waitFor(1, TimeUnit.MINUTES)) {
      process.destroyForcibly();
      throw new IllegalStateException("The command did not end");
    }
    return new Program(
        process.exitValue(), Files.readString(printed), Files.readString(complained));
  }

  public record Program(int exitCode, String printed, String complained) {}
}
