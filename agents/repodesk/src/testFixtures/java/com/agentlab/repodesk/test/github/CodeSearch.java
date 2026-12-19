package com.agentlab.repodesk.test.github;

import com.agentlab.repodesk.test.github.SearchQuery.Phrase;
import com.agentlab.repodesk.test.github.SearchQuery.Qualifier;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RequiredArgsConstructor
final class CodeSearch {

  private static final int LINES_AROUND = 3;
  private static final int PASSAGES = 2;
  private static final Map<String, List<String>> ENDINGS =
      Map.of(
          "java", List.of("java"),
          "markdown", List.of("md"),
          "yaml", List.of("yml", "yaml"),
          "python", List.of("py"),
          "groovy", List.of("gradle", "groovy"),
          "gradle", List.of("gradle"),
          "json", List.of("json"),
          "shell", List.of("sh"),
          "xml", List.of("xml"));

  private record Hit(String path, long count, List<String> passages) {}

  private final String repository;

  List<Map<String, Object>> find(Map<String, String> files, String text) {
    var query = SearchQuery.ofCode(text);
    return files.entrySet().stream()
        .filter(file -> query.fits(file.getKey(), this::fits))
        .filter(file -> query.hasWordsOf(phrase -> phrase.isIn(file.getValue())))
        .map(file -> hit(file.getKey(), file.getValue(), query))
        .sorted(Comparator.comparingLong(Hit::count).reversed().thenComparing(Hit::path))
        .map(this::item)
        .toList();
  }

  private boolean fits(String path, Qualifier qualifier) {
    var value = qualifier.value();
    var name = path.substring(path.lastIndexOf('/') + 1);
    return switch (qualifier.name()) {
      case "repo" -> value.equalsIgnoreCase(repository);
      case "in" -> {
        if (!"file".equals(value)) {
          throw new UnknownQualifierException("in:" + value);
        }
        yield true;
      }
      case "path" -> (path + "/").startsWith(value.replaceAll("^/|/$", "") + "/");
      case "filename" -> name.toLowerCase(Locale.ROOT).contains(value.toLowerCase(Locale.ROOT));
      case "extension" -> name.endsWith("." + value);
      case "language" -> {
        var endings = ENDINGS.get(value.toLowerCase(Locale.ROOT));
        if (endings == null) {
          throw new UnknownQualifierException("language:" + value);
        }
        yield endings.stream().anyMatch(ending -> name.endsWith("." + ending));
      }
      default -> throw new UnknownQualifierException(qualifier.name());
    };
  }

  private static Hit hit(String path, String text, SearchQuery query) {
    var searched = query.phrases().stream().filter(phrase -> !phrase.excluded()).toList();
    var count =
        searched.stream().mapToLong(phrase -> phrase.pattern().matcher(text).results().count());
    return new Hit(path, count.sum(), passages(text, searched));
  }

  private static List<String> passages(String text, List<Phrase> phrases) {
    var lines = text.lines().toList();
    var passages = new ArrayList<String>();
    for (var phrase : phrases) {
      for (var i = 0; i < lines.size() && passages.size() < PASSAGES; i++) {
        if (phrase.isIn(lines.get(i))) {
          var to = Math.min(lines.size(), i + LINES_AROUND + 1);
          passages.add(String.join("\n", lines.subList(Math.max(0, i - LINES_AROUND), to)));
          i = to;
        }
      }
    }
    return passages.stream().distinct().toList();
  }

  private Map<String, Object> item(Hit hit) {
    return Map.of(
        "path",
        hit.path(),
        "repository",
        repository,
        "text_matches",
        hit.passages().stream().map(passage -> Map.of("fragment", passage)).toList());
  }
}
