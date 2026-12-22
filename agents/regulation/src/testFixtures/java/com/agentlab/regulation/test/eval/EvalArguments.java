package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.test.support.SavedRun;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public record EvalArguments(Path folder, List<String> only, boolean hasKey) {

  private static final String ONLY = "--only=";
  private static final String OPTION = "--";

  public EvalArguments {
    only = List.copyOf(only);
  }

  public static EvalArguments parse(List<String> arguments, Path newFolder, boolean hasKey) {
    arguments.stream()
        .filter(argument -> argument.startsWith(OPTION) && !argument.startsWith(ONLY))
        .findFirst()
        .ifPresent(argument -> {
          throw new IllegalArgumentException("Unknown argument " + argument);
        });
    return new EvalArguments(folder(arguments, newFolder), only(arguments), hasKey);
  }

  private static List<String> only(List<String> arguments) {
    var options = arguments.stream().filter(argument -> argument.startsWith(ONLY)).toList();
    var only =
        options.stream()
            .flatMap(option -> Arrays.stream(option.substring(ONLY.length()).split(",")))
            .filter(id -> !id.isBlank())
            .toList();
    if (!options.isEmpty() && only.isEmpty()) {
      throw new IllegalArgumentException("--only names no question");
    }
    return only;
  }

  private static Path folder(List<String> arguments, Path newFolder) {
    var folders = arguments.stream().filter(argument -> !argument.startsWith(OPTION)).toList();
    if (folders.isEmpty()) {
      return newFolder;
    }
    if (folders.size() > 1) {
      throw new IllegalArgumentException("Name one saved run, not " + folders);
    }
    var folder = Path.of(folders.getFirst());
    if (!new SavedRun(folder).isStarted()) {
      throw new IllegalArgumentException("No saved run in " + folder);
    }
    return folder;
  }
}
