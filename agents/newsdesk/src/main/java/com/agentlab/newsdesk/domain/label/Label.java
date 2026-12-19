package com.agentlab.newsdesk.domain.label;

import com.agentlab.newsdesk.domain.digest.Category;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public record Label(boolean inScope, @Nullable Category category) {

  public static final String NO_CATEGORY = "none";

  static Optional<Label> inScope(String category) {
    if (NO_CATEGORY.equalsIgnoreCase(category)) {
      return Optional.of(new Label(true, null));
    }
    return Arrays.stream(Category.values())
        .filter(known -> known.name().equalsIgnoreCase(category))
        .findFirst()
        .map(known -> new Label(true, known));
  }

  static Label outOfScope() {
    return new Label(false, null);
  }

  public String categoryName() {
    return category == null ? NO_CATEGORY : category.name().toLowerCase(Locale.ROOT);
  }

  @Override
  public String toString() {
    return inScope ? "y " + categoryName() : "n";
  }
}
