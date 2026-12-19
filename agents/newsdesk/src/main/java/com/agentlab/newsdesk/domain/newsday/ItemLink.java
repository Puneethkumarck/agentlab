package com.agentlab.newsdesk.domain.newsday;

import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

public record ItemLink(String value) {

  private static final Pattern ABSOLUTE_HTTP =
      Pattern.compile(
          "(https?://[^\\s/?#][^\\s?#]*)(?:\\?([^\\s#]*))?(#\\S*)?", Pattern.CASE_INSENSITIVE);
  private static final Pattern TRACKING_PARAMETER =
      Pattern.compile("utm_.*", Pattern.CASE_INSENSITIVE);

  public static Optional<ItemLink> parse(String raw) {
    var parts = ABSOLUTE_HTTP.matcher(raw.strip());
    if (!parts.matches()) {
      return Optional.empty();
    }
    var fragment = parts.group(3) == null ? "" : parts.group(3);
    return Optional.of(new ItemLink(parts.group(1) + withoutTracking(parts.group(2)) + fragment));
  }

  private static String withoutTracking(@Nullable String query) {
    if (query == null) {
      return "";
    }
    var parameters = query.split("&", -1);
    var kept =
        Arrays.stream(parameters)
            .filter(parameter -> !TRACKING_PARAMETER.matcher(parameter).matches())
            .toList();
    return kept.isEmpty() ? "" : "?" + String.join("&", kept);
  }
}
