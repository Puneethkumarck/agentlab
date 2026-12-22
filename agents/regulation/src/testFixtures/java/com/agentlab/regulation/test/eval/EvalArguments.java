package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.test.support.SavedRun;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public record EvalArguments(Path folder, List<String> only, EvalVariant variant, boolean hasKey) {

  private static final String ONLY = "--only=";
  private static final String VARIANT = "--variant=";
  private static final List<String> OPTIONS = List.of(ONLY, VARIANT);
  private static final String OPTION = "--";

  public EvalArguments {
    only = List.copyOf(only);
    var saved = new SavedRun(folder);
    if (saved.isStarted() && !saved.about().variant().equals(variant.toString())) {
      throw new IllegalArgumentException(
          "The run in %s was made with %s, not %s"
              .formatted(folder, saved.about().variant(), variant));
    }
  }

  public static EvalArguments parse(List<String> arguments, Path newFolder, boolean hasKey) {
    arguments.stream()
        .filter(argument -> argument.startsWith(OPTION))
        .filter(argument -> OPTIONS.stream().noneMatch(argument::startsWith))
        .findFirst()
        .ifPresent(argument -> {
          throw new IllegalArgumentException("Unknown argument " + argument);
        });
    var folder = folder(arguments, newFolder);
    return new EvalArguments(folder, only(arguments), variant(arguments, folder), hasKey);
  }

  private static EvalVariant variant(List<String> arguments, Path folder) {
    var names =
        arguments.stream()
            .filter(argument -> argument.startsWith(VARIANT))
            .map(argument -> argument.substring(VARIANT.length()))
            .toList();
    if (names.size() > 1) {
      throw new IllegalArgumentException("Name one variant, not " + names);
    }
    if (!names.isEmpty()) {
      return EvalVariant.of(names.getFirst());
    }
    var saved = new SavedRun(folder);
    return saved.isStarted() ? EvalVariant.of(saved.about().variant()) : EvalVariant.GRAPH;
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
