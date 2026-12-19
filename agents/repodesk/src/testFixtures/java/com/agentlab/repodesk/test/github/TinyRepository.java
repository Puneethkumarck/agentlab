package com.agentlab.repodesk.test.github;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

final class TinyRepository {

  static final String COMMIT = "1f0c3e5a7b9d2f4a6c8e0b1d3f5a7c9e1b3d5f70";

  private static final String MISSING =
      "Failed to get file contents. The path does not point to a file or directory, or the file"
          + " does not exist in the repository.";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final String name;
  private final Map<String, String> files = new TreeMap<>();

  TinyRepository(String name, Path folder) {
    this.name = name;
    try (var found = Files.walk(folder)) {
      for (var file : found.filter(Files::isRegularFile).toList()) {
        files.put(folder.relativize(file).toString(), Files.readString(file));
      }
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
  }

  void put(String path, String text) {
    files.put(path, text);
  }

  Map<String, Object> read(String path) {
    if (files.containsKey(path)) {
      return file(path, files.get(path));
    }
    var folder = path.isEmpty() ? "" : path + "/";
    var entries = entries(folder);
    if (!entries.isEmpty()) {
      return text(JSON.writeValueAsString(entries));
    }
    var similar =
        files.keySet().stream()
            .filter(candidate -> !path.contains("/") && candidate.endsWith("/" + path))
            .toList();
    return similar.isEmpty()
        ? error(MISSING)
        : text(
            "Resolved potential matches in the repository tree (resolved refs: {\"Ref\":"
                + "\"refs/heads/main\",\"SHA\":\""
                + COMMIT
                + "\"}, matching files: "
                + JSON.writeValueAsString(similar)
                + ").");
  }

  Map<String, Object> search(String query) {
    var words =
        Arrays.stream(query.split(" "))
            .filter(word -> !word.isBlank() && !word.contains(":"))
            .toList();
    var items =
        files.entrySet().stream()
            .filter(file -> words.stream().allMatch(file.getValue()::contains))
            .map(file ->
                Map.of(
                    "path", file.getKey(),
                    "repository", name,
                    "text_matches", List.of(Map.of("fragment", fragment(file.getValue(), words)))))
            .toList();
    return text(
        JSON.writeValueAsString(
            Map.of("total_count", items.size(), "incomplete_results", false, "items", items)));
  }

  static Map<String, Object> text(String text) {
    return Map.of("content", List.of(Map.of("type", "text", "text", text)));
  }

  static Map<String, Object> error(String text) {
    return Map.of("content", List.of(Map.of("type", "text", "text", text)), "isError", true);
  }

  private Map<String, Object> file(String path, String text) {
    var uri = "repo://" + name + "/sha/" + COMMIT + "/contents/" + path;
    Map<String, Object> resource =
        path.endsWith(".png")
            ? Map.of(
                "uri",
                uri,
                "mimeType",
                "image/png",
                "blob",
                Base64.getEncoder().encodeToString(text.getBytes()))
            : Map.of("uri", uri, "mimeType", "text/plain; charset=utf-8", "text", text);
    return Map.of(
        "content",
        List.of(
            Map.of("type", "text", "text", "successfully downloaded file (SHA: " + COMMIT + ")"),
            Map.of("type", "resource", "resource", resource)));
  }

  private List<Map<String, Object>> entries(String folder) {
    return files.keySet().stream()
        .filter(file -> file.startsWith(folder))
        .map(file -> file.substring(folder.length()).split("/", 2))
        .collect(
            Collectors.toMap(
                parts -> folder + parts[0],
                parts -> parts.length > 1,
                Boolean::logicalOr,
                TreeMap::new))
        .entrySet()
        .stream()
        .map(entry ->
            Map.<String, Object>of(
                "path", entry.getKey(),
                "type", entry.getValue() ? "dir" : "file",
                "size", entry.getValue() ? 0 : files.get(entry.getKey()).length()))
        .toList();
  }

  private static String fragment(String text, List<String> words) {
    return text.lines()
        .filter(line -> words.stream().anyMatch(line::contains))
        .findFirst()
        .orElse("");
  }
}
