package com.agentlab.repodesk.domain.repository;

import java.util.regex.Pattern;

public record RepositoryName(String owner, String name) {

  private static final Pattern FULL_NAME =
      Pattern.compile("([A-Za-z0-9-]+)/(?!\\.{1,2}$)([A-Za-z0-9._-]+)");

  public static RepositoryName of(String fullName) {
    var match = FULL_NAME.matcher(fullName);
    if (!match.matches()) {
      throw new IllegalArgumentException("A repository is named owner/name: " + fullName);
    }
    return new RepositoryName(match.group(1), match.group(2));
  }

  public boolean matches(String fullName) {
    return toString().equalsIgnoreCase(fullName);
  }

  @Override
  public String toString() {
    return owner + "/" + name;
  }
}
