package com.agentlab.regulation.test.corpus;

import static java.nio.charset.StandardCharsets.UTF_8;
import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import lombok.SneakyThrows;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class Git {

  private static final int NOT_IGNORED = 1;

  public static boolean ignores(Path file) {
    var run = run("check-ignore", "--no-index", file.toString());
    if (run.status() > NOT_IGNORED) {
      throw new IllegalStateException("git check-ignore ended with " + run.status());
    }
    return run.status() == 0;
  }

  public static List<String> tracked(Path folder) {
    var run = run("ls-files", "--", folder.toString());
    if (run.status() != 0) {
      throw new IllegalStateException("git ls-files ended with " + run.status());
    }
    return run.output().lines().toList();
  }

  @SneakyThrows
  private static Run run(String command, String... arguments) {
    var all = Stream.concat(Stream.of("git", command), Stream.of(arguments)).toList();
    var process = new ProcessBuilder(all).redirectError(ProcessBuilder.Redirect.INHERIT).start();
    var output = new String(process.getInputStream().readAllBytes(), UTF_8);
    return new Run(process.waitFor(), output);
  }

  private record Run(int status, String output) {}
}
