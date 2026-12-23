package com.agentlab.regulation.test.savedruns;

import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.config.OtherVariant;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public record PrintedCommand(TestDatabase database, boolean hasKey, List<String> settings) {

  private static final Pattern EMBEDDING_LIBRARY = Pattern.compile("\\[W:onnxruntime:");
  private static final Pattern TITLE = Pattern.compile("# Saved run (\\S+)");

  public PrintedCommand(TestDatabase database) {
    this(database, true, List.of());
  }

  public PrintedCommand withoutKey() {
    return new PrintedCommand(database, false, settings);
  }

  public PrintedCommand with(String... more) {
    return new PrintedCommand(database, hasKey, List.of(more));
  }

  public static String idOf(String printed) {
    return TITLE.matcher(printed).results().map(title -> title.group(1)).findFirst().orElseThrow();
  }

  public String run(String... arguments) throws Exception {
    var printed = new ByteArrayOutputStream();
    new SavedRunsCommand(
            SavedRunsCommand.database(database.url(), database.username(), database.password()),
            new PrintStream(printed, true, StandardCharsets.UTF_8),
            ZoneOffset.UTC,
            new BranchingAgent(
                hasKey,
                needed ->
                    OtherVariant.contextOn(
                        database,
                        Stream.concat(needed.stream(), settings.stream()).toArray(String[]::new))))
        .run(List.of(arguments));
    return printed.toString(StandardCharsets.UTF_8);
  }

  public Program asProgram(String... arguments) throws Exception {
    var command =
        Stream.concat(
                Stream.of(
                    Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                    "--enable-native-access=ALL-UNNAMED",
                    "-cp",
                    System.getProperty("java.class.path"),
                    SavedRuns.class.getName()),
                Stream.of(arguments))
            .toList();
    var builder = new ProcessBuilder(command);
    var printed = Files.createTempFile("saved-runs", ".out");
    var complained = Files.createTempFile("saved-runs", ".err");
    builder.redirectOutput(printed.toFile()).redirectError(complained.toFile());
    var environment = builder.environment();
    environment.remove("ANTHROPIC_API_KEY");
    if (hasKey) {
      environment.put("ANTHROPIC_API_KEY", "test-key-not-real");
    }
    environment.put("SPRING_AI_ANTHROPIC_BASEURL", SharedWireMock.baseUrl());
    environment.put("REGULATION_CORPUS_DIR", "src/testFixtures/corpus");
    environment.put("DATABASE_HOST", database.host());
    environment.put("DATABASE_PORT", Integer.toString(database.port()));
    environment.put("DATABASE_NAME", database.name());
    environment.put("DATABASE_USERNAME", database.username());
    environment.put("DATABASE_PASSWORD", database.password());
    environment.put("TZ", "UTC");
    var process = builder.start();
    if (!process.waitFor(1, TimeUnit.MINUTES)) {
      process.destroyForcibly();
      throw new IllegalStateException("The command did not end");
    }
    return new Program(
        process.exitValue(), Files.readString(printed), Files.readString(complained));
  }

  public record Program(int exitCode, String printed, String complained) {

    public List<String> complaintsOfOurs() {
      return complained
          .lines()
          .filter(line -> !line.isBlank() && !EMBEDDING_LIBRARY.matcher(line).find())
          .toList();
    }
  }
}
