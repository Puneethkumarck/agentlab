package com.agentlab.repodesk.test.github;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@NoArgsConstructor(access = PRIVATE)
final class McpResults {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  static Map<String, Object> text(String text) {
    return Map.of("content", List.of(Map.of("type", "text", "text", text)));
  }

  static Map<String, Object> error(String text) {
    return Map.of("content", List.of(Map.of("type", "text", "text", text)), "isError", true);
  }

  static Map<String, Object> json(Object value) {
    return text(JSON.writeValueAsString(value));
  }

  static Map<String, Object> only(Map<String, Object> item, Map<String, Object> arguments) {
    var kept = new LinkedHashMap<>(item);
    if (arguments.get("fields") instanceof List<?> fields) {
      kept.keySet().retainAll(fields);
    }
    return kept;
  }

  static <T> List<T> page(List<T> all, Map<String, Object> arguments) {
    var size = number(arguments, "perPage", 30);
    var from = Math.min(all.size(), (number(arguments, "page", 1) - 1) * size);
    return all.subList(from, Math.min(all.size(), from + size));
  }

  static int number(Map<String, Object> arguments, String name, int otherwise) {
    return arguments.get(name) instanceof Number number ? number.intValue() : otherwise;
  }
}
