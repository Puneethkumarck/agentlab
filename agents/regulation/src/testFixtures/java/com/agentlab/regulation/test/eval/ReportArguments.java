package com.agentlab.regulation.test.eval;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public record ReportArguments(List<Path> before, List<Path> after, Path file) {

  private static final String BEFORE = "--before=";
  private static final String AFTER = "--after=";
  private static final String FILE = "--file=";
  private static final List<String> OPTIONS = List.of(BEFORE, AFTER, FILE);

  public ReportArguments {
    before = List.copyOf(before);
    after = List.copyOf(after);
  }

  public static ReportArguments parse(List<String> arguments) {
    arguments.stream()
        .filter(argument -> OPTIONS.stream().noneMatch(argument::startsWith))
        .findFirst()
        .ifPresent(argument -> {
          throw new IllegalArgumentException("Unknown argument " + argument);
        });
    var after = paths(arguments, AFTER);
    var file = paths(arguments, FILE);
    if (after.isEmpty() || file.size() != 1) {
      throw new IllegalArgumentException(
          "Name the runs and the file: [--before=<run>,<run>] --after=<run>,<run> --file=<file>");
    }
    return new ReportArguments(paths(arguments, BEFORE), after, file.getFirst());
  }

  private static List<Path> paths(List<String> arguments, String option) {
    return arguments.stream()
        .filter(argument -> argument.startsWith(option))
        .flatMap(argument -> Arrays.stream(argument.substring(option.length()).split(",")))
        .filter(path -> !path.isBlank())
        .map(Path::of)
        .toList();
  }
}
