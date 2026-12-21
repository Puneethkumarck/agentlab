package com.agentlab.repodesk.domain.project;

import com.agentlab.repodesk.domain.repository.CappedText;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

import org.jspecify.annotations.Nullable;

public record ShownPage(List<ProjectItem> items, @Nullable String cut) {

  private static final String BODY = "body";
  private static final int CHARS_AROUND_AN_ITEM = 80;

  public static ShownPage of(ProjectPage page, int maxChars, ToIntFunction<Object> size) {
    var shown = new ArrayList<ProjectItem>();
    var left = maxChars;
    var maxBody = maxBody(page.items(), maxChars, size);
    for (var item : page.items()) {
      var fitted = withShortBody(item, maxBody, size);
      left -= size.applyAsInt(fitted.facts()) + CHARS_AROUND_AN_ITEM;
      if (left < 0) {
        break;
      }
      shown.add(fitted);
    }
    var hidden =
        page.items().stream()
            .skip(shown.size())
            .map(item -> item.source().path())
            .distinct()
            .toList();
    return new ShownPage(
        List.copyOf(shown),
        hidden.isEmpty()
            ? null
            : "Cut: %d of the %d items on this page are shown. Not shown: %s. Read them one by one, or narrow the list."
                .formatted(shown.size(), page.items().size(), String.join(", ", hidden)));
  }

  private static int maxBody(List<ProjectItem> items, int maxChars, ToIntFunction<Object> size) {
    var bodies =
        items.stream()
            .filter(item -> item.facts().containsKey(BODY))
            .map(item -> size.applyAsInt(item.facts().get(BODY)))
            .sorted()
            .toList();
    var all =
        items.stream().mapToInt(item -> size.applyAsInt(item.facts()) + CHARS_AROUND_AN_ITEM).sum();
    var room = maxChars - (all - bodies.stream().mapToInt(Integer::intValue).sum());
    for (var index = 0; index < bodies.size(); index++) {
      var share = Math.max(1, room / (bodies.size() - index));
      if (bodies.get(index) > share) {
        return share;
      }
      room -= bodies.get(index);
    }
    return Integer.MAX_VALUE;
  }

  private static ProjectItem withShortBody(
      ProjectItem item, int maxBody, ToIntFunction<Object> size) {
    if (!(item.facts().get(BODY) instanceof String body) || size.applyAsInt(body) <= maxBody) {
      return item;
    }
    var capped =
        CappedText.fitted(body, Math.max(1, maxBody - CHARS_AROUND_AN_ITEM), size, CappedText::of);
    return item.with(BODY, capped.text())
        .with(
            "body_cut",
            "the first %d of %d characters".formatted(capped.text().length(), body.length()));
  }
}
