package com.agentlab.newsdesk.domain.label;

import com.agentlab.newsdesk.domain.newsday.ItemLink;

import java.util.Optional;

public record LabelRow(String link, String inScope, String category) {

  static final String YES = "y";
  static final String NO = "n";

  public LabelRow {
    link = link.strip();
    inScope = inScope.strip();
    category = category.strip();
  }

  boolean isLabelled() {
    return !inScope.isEmpty() || !category.isEmpty();
  }

  ItemLink itemLink() {
    return ItemLink.parse(link).orElseGet(() -> new ItemLink(link));
  }

  Optional<Label> label() {
    if (YES.equalsIgnoreCase(inScope)) {
      return Label.inScope(category);
    }
    return NO.equalsIgnoreCase(inScope) && category.isEmpty()
        ? Optional.of(Label.outOfScope())
        : Optional.empty();
  }

  Optional<String> problem() {
    if (label().isPresent()) {
      return Optional.empty();
    }
    if (inScope.isEmpty()) {
      return Optional.of("is not labelled yet");
    }
    if (NO.equalsIgnoreCase(inScope)) {
      return Optional.of("is marked n but has the category '%s'".formatted(category));
    }
    if (!YES.equalsIgnoreCase(inScope)) {
      return Optional.of("has the mark '%s', not y or n".formatted(inScope));
    }
    return Optional.of(
        category.isEmpty()
            ? "is marked y but has no category"
            : "has the unknown category '%s'".formatted(category));
  }
}
