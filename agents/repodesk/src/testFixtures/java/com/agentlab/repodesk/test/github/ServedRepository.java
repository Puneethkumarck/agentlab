package com.agentlab.repodesk.test.github;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

final class ServedRepository {

  private static final String MISSING =
      "Failed to get file contents. The path does not point to a file or directory, or the file"
          + " does not exist in the repository.";
  private static final int NEAR_MISSES = 3;

  private final String name;
  private final String commit;
  private final Map<String, byte[]> files;
  private final Map<String, String> texts = new TreeMap<>();

  ServedRepository(RepositoryCopy copy) {
    this.name = copy.repository();
    this.commit = copy.commit();
    this.files = new TreeMap<>(copy.files());
    files.forEach((path, bytes) -> text(path, bytes).ifPresent(text -> texts.put(path, text)));
  }

  void put(String path, String text) {
    files.put(path, text.getBytes(StandardCharsets.UTF_8));
    texts.put(path, text);
  }

  Map<String, Object> read(Map<String, Object> arguments) {
    var path = arguments.getOrDefault("path", "").toString().replaceAll("^/|/$", "");
    if (files.containsKey(path)) {
      return file(path, files.get(path));
    }
    var entries = entries(path.isEmpty() ? "" : path + "/");
    if (!entries.isEmpty()) {
      return McpResults.json(
          entries.stream().map(entry -> McpResults.only(entry, arguments)).toList());
    }
    var similar = similar(path);
    return similar.isEmpty()
        ? McpResults.error(MISSING)
        : McpResults.text(
            "Resolved potential matches in the repository tree (resolved refs: {\"Ref\":"
                + "\"refs/heads/main\",\"SHA\":\""
                + commit
                + "\"}, matching files: "
                + similar.stream()
                    .map(file -> '"' + file + '"')
                    .collect(Collectors.joining(",", "[", "]"))
                + ").");
  }

  Map<String, Object> search(Map<String, Object> arguments) {
    var found = new CodeSearch(name).find(texts, arguments.get("query").toString());
    return McpResults.json(
        Map.of(
            "total_count",
            found.size(),
            "incomplete_results",
            false,
            "items",
            McpResults.page(found, arguments).stream()
                .map(item -> McpResults.only(item, arguments))
                .toList()));
  }

  private List<String> similar(String path) {
    var folders =
        files.keySet().stream()
            .flatMap(file ->
                IntStream.range(0, file.length())
                    .filter(at -> file.charAt(at) == '/')
                    .mapToObj(at -> file.substring(0, at + 1)));
    return Stream.concat(files.keySet().stream(), folders)
        .filter(one -> one.endsWith(path) || one.endsWith(path + "/"))
        .distinct()
        .sorted()
        .limit(NEAR_MISSES)
        .toList();
  }

  private Map<String, Object> file(String path, byte[] bytes) {
    var uri = "repo://" + name + "/sha/" + commit + "/contents/" + path;
    var text = texts.get(path);
    var kind = text == null ? "binary" : text.isEmpty() ? "empty" : "text";
    Map<String, Object> resource =
        text == null
            ? Map.of(
                "uri",
                uri,
                "mimeType",
                binaryType(path),
                "blob",
                Base64.getEncoder().encodeToString(bytes))
            : Map.of(
                "uri",
                uri,
                "mimeType",
                text.isEmpty() ? "text/plain" : "text/plain; charset=utf-8",
                "text",
                text);
    return Map.of(
        "content",
        List.of(
            Map.of(
                "type",
                "text",
                "text",
                "successfully downloaded " + kind + " file (SHA: " + sha(bytes) + ")"),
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
        .sorted(Comparator.comparing(entry -> entry.getKey() + (entry.getValue() ? "/" : "")))
        .map(entry ->
            Map.<String, Object>of(
                "path", entry.getKey(),
                "type", entry.getValue() ? "dir" : "file",
                "size", entry.getValue() ? 0 : files.get(entry.getKey()).length))
        .toList();
  }

  private static Optional<String> text(String path, byte[] bytes) {
    if (path.endsWith(".png")) {
      return Optional.empty();
    }
    try {
      var text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
      return Optional.of(text).filter(decoded -> decoded.indexOf('\0') < 0);
    } catch (CharacterCodingException binary) {
      return Optional.empty();
    }
  }

  private static String binaryType(String path) {
    return Stream.of(Map.entry(".png", "image/png"), Map.entry(".jar", "application/zip"))
        .filter(type -> path.endsWith(type.getKey()))
        .map(Map.Entry::getValue)
        .findFirst()
        .orElse("application/octet-stream");
  }

  private static String sha(byte[] bytes) {
    try {
      var digest = MessageDigest.getInstance("SHA-1");
      digest.update(("blob " + bytes.length + "\0").getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest.digest(bytes));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }
}
