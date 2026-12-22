package com.agentlab.regulation.test.savedruns;

import com.agentlab.regulation.domain.answer.Branch;
import com.agentlab.regulation.domain.answer.BranchPoint;
import com.agentlab.regulation.domain.answer.SavedRunId;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

record BranchArguments(String run, int step, @Nullable String file, @Nullable Integer lookup) {

  private static final String RESULT = "--result=";
  private static final String CALL = "--call=";
  private static final Pattern NUMBER = Pattern.compile("\\d{1,4}");

  static BranchArguments parse(List<String> arguments) {
    if (arguments.size() < 3) {
      throw SavedRunsCommand.wrongUse();
    }
    var options = arguments.subList(3, arguments.size());
    var file = only(options, RESULT);
    var lookup = only(options, CALL);
    var known = (file == null ? 0 : 1) + (lookup == null ? 0 : 1);
    if (known != options.size() || (file == null && lookup != null)) {
      throw SavedRunsCommand.wrongUse();
    }
    return new BranchArguments(
        arguments.get(1), number(arguments.get(2)), file, lookup == null ? null : number(lookup));
  }

  Branch toBranch(SavedRunId id) {
    return new Branch(
        new BranchPoint(id, step), file == null ? null : new Branch.Change(lookup, text(file)));
  }

  private static String text(String file) {
    var path = Path.of(file).toAbsolutePath();
    try {
      var text = Files.readString(path);
      if (text.isBlank()) {
        throw new IllegalArgumentException(path + " is empty; write what the lookup should return");
      }
      return text.strip();
    } catch (IOException failure) {
      throw new IllegalArgumentException(path + " cannot be read", failure);
    }
  }

  private static @Nullable String only(List<String> options, String name) {
    return options.stream()
        .filter(option -> option.startsWith(name))
        .map(option -> option.substring(name.length()))
        .findFirst()
        .orElse(null);
  }

  private static int number(String text) {
    if (!NUMBER.matcher(text).matches()) {
      throw SavedRunsCommand.wrongUse();
    }
    return Integer.parseInt(text);
  }
}
