package com.agentlab.coach.domain.session;

import java.util.regex.Pattern;

public record Learner(String name) {

  public static final String NAME = "[a-z0-9][a-z0-9-]{0,63}";
  public static final String NAME_RULE =
      "must be 1 to 64 lower-case letters, digits and hyphens, and not start with a hyphen";
  private static final Pattern FORM = Pattern.compile(NAME);

  public Learner {
    if (!FORM.matcher(name).matches()) {
      throw new IllegalArgumentException(
          "A learner's name is 1 to 64 lower-case letters, digits and hyphens");
    }
  }
}
