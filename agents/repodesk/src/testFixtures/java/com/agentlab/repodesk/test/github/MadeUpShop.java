package com.agentlab.repodesk.test.github;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.toMap;
import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@NoArgsConstructor(access = PRIVATE)
public final class MadeUpShop {

  static final String REPOSITORY = "acme/shop";
  static final String COMMIT = "1f0c3e5a7b9d2f4a6c8e0b1d3f5a7c9e1b3d5f70";

  private static final Path FILES = Path.of("src/testFixtures/tiny-repository");
  private static final Path PROJECT = Path.of("src/testFixtures/tiny-project");
  private static final String ADDRESS = "https://github.com/" + REPOSITORY + "/";
  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final TypeReference<List<Map<String, Object>>> ITEMS = new TypeReference<>() {};
  private static final TypeReference<Map<String, List<Map<String, Object>>>> ITEMS_BY_ID =
      new TypeReference<>() {};

  public static RepositoryCopy load() {
    try {
      return new RepositoryCopy(REPOSITORY, COMMIT, files(FILES), project());
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
  }

  private static ProjectData project() throws IOException {
    var pullRequests =
        read("pull-requests.json", ITEMS).stream().map(MadeUpShop::pullRequest).toList();
    return new ProjectData(
        read("issues.json", ITEMS).stream().map(issue -> item(issue, "issues/")).toList(),
        pullRequests,
        comments(read("comments.json", ITEMS_BY_ID)),
        pullRequests.stream()
            .collect(toMap(pull -> pull.get("number").toString(), pull -> changedFiles())),
        reviews(read("reviews.json", ITEMS_BY_ID)),
        read("runs.json", ITEMS).stream().map(MadeUpShop::run).toList(),
        jobs(read("jobs.json", ITEMS_BY_ID)),
        logs());
  }

  private static Map<String, Object> item(Map<String, Object> saved, String kind) {
    var item = new LinkedHashMap<>(saved);
    item.put("user", person(saved.get("user")));
    item.put("html_url", ADDRESS + kind + saved.get("number"));
    item.put("reactions", Map.of("total_count", 0));
    return item;
  }

  private static Map<String, Object> pullRequest(Map<String, Object> saved) {
    var pull = item(saved, "pull/");
    pull.put("merged", saved.get("merged_at") != null);
    pull.put("head", Map.of("ref", saved.get("head"), "sha", COMMIT));
    pull.put("base", Map.of("ref", "main", "sha", COMMIT));
    return pull;
  }

  private static List<Map<String, Object>> changedFiles() {
    return List.of(
        Map.of(
            "filename", "docs/adr/0001-refunds-by-hand.md",
            "status", "added",
            "additions", 12,
            "deletions", 3,
            "patch", "@@ patch of a branch @@"));
  }

  private static Map<String, List<Map<String, Object>>> comments(
      Map<String, List<Map<String, Object>>> saved) {
    var comments = new LinkedHashMap<String, List<Map<String, Object>>>();
    saved.forEach((number, all) ->
        comments.put(
            number,
            all.stream()
                .map(comment -> {
                  Map<String, Object> full = new LinkedHashMap<>(comment);
                  full.put("user", person(comment.get("user")));
                  full.put("html_url", ADDRESS + "issues/" + number + "#issuecomment-1");
                  return full;
                })
                .toList()));
    return comments;
  }

  private static Map<String, List<Map<String, Object>>> reviews(
      Map<String, List<Map<String, Object>>> saved) {
    var reviews = new LinkedHashMap<String, List<Map<String, Object>>>();
    saved.forEach((number, all) ->
        reviews.put(
            number,
            all.stream()
                .map(review -> {
                  Map<String, Object> full = new LinkedHashMap<>(review);
                  full.put("user", person(review.get("user")));
                  full.put("html_url", ADDRESS + "pull/" + number + "#pullrequestreview-1");
                  return full;
                })
                .toList()));
    return reviews;
  }

  private static Map<String, Object> run(Map<String, Object> saved) {
    var run = new LinkedHashMap<>(saved);
    run.put("head_commit", Map.of("message", "A long commit message"));
    run.put("actor", person("kim-ode"));
    run.put("html_url", ADDRESS + "actions/runs/" + saved.get("id"));
    return run;
  }

  private static Map<String, List<Map<String, Object>>> jobs(
      Map<String, List<Map<String, Object>>> saved) {
    var jobs = new LinkedHashMap<String, List<Map<String, Object>>>();
    saved.forEach((run, all) ->
        jobs.put(
            run,
            all.stream()
                .map(job -> {
                  Map<String, Object> full = new LinkedHashMap<>(job);
                  full.put("run_id", Integer.parseInt(run));
                  full.put("status", "completed");
                  full.put("workflow_name", "504".equals(run) ? "eval" : "check");
                  full.put("html_url", ADDRESS + "actions/runs/" + run + "/job/" + job.get("id"));
                  return full;
                })
                .toList()));
    return jobs;
  }

  private static Map<String, String> logs() throws IOException {
    var logs = new LinkedHashMap<String, String>();
    files(PROJECT.resolve("logs"))
        .forEach((name, bytes) ->
            logs.put(name.replace(".txt", ""), new String(bytes, UTF_8).stripTrailing()));
    return logs;
  }

  private static Map<String, Object> person(Object login) {
    return Map.of(
        "login", login, "id", 1, "avatar_url", "https://avatars.githubusercontent.com/u/1?v=4");
  }

  private static <T> T read(String file, TypeReference<T> type) throws IOException {
    return JSON.readValue(Files.readString(PROJECT.resolve(file)), type);
  }

  private static Map<String, byte[]> files(Path folder) throws IOException {
    var files = new TreeMap<String, byte[]>();
    try (var found = Files.walk(folder)) {
      for (var file : found.filter(Files::isRegularFile).toList()) {
        files.put(folder.relativize(file).toString(), Files.readAllBytes(file));
      }
    }
    return files;
  }
}
