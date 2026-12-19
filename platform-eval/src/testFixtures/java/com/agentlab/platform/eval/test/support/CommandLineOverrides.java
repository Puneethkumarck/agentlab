package com.agentlab.platform.eval.test.support;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

public final class CommandLineOverrides {

  private CommandLineOverrides() {}

  public static String[] merged(List<String> overrides, String[] args) {
    var named = Arrays.stream(args).map(CommandLineOverrides::key).toList();
    return Stream.concat(
            overrides.stream().filter(override -> !named.contains(key(override))),
            Arrays.stream(args))
        .toArray(String[]::new);
  }

  private static String key(String argument) {
    var equals = argument.indexOf('=');
    return equals < 0 ? argument : argument.substring(0, equals);
  }
}
