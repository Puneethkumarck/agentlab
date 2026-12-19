package com.agentlab.newsdesk.infrastructure.corpus;

import java.util.Optional;
import java.util.regex.Pattern;

record ManifestEntry(String status, String name) {

  private static final String FETCHED = "200";
  private static final Pattern LINE =
      Pattern.compile("\\S+ (\\S+) \\d+ ([A-Za-z0-9][\\w-]*) \\S+(?: \\S+)?");
  private static final Pattern PAGE = Pattern.compile("-\\d+$");

  static Optional<ManifestEntry> parse(String line) {
    var columns = LINE.matcher(line);
    return columns.matches()
        ? Optional.of(new ManifestEntry(columns.group(1), columns.group(2)))
        : Optional.empty();
  }

  boolean isFetched() {
    return FETCHED.equals(status);
  }

  String feed() {
    return PAGE.matcher(name).replaceFirst("");
  }

  String fileName() {
    return name + ".xml";
  }
}
