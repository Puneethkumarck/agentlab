package com.agentlab.repodesk.test.github;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

final class TinyProject {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final TypeReference<List<Map<String, Object>>> ITEMS = new TypeReference<>() {};
  private static final TypeReference<Map<String, List<Map<String, Object>>>> ITEMS_BY_ID =
      new TypeReference<>() {};

  private final String name;
  private final Path folder;
  private final List<Map<String, Object>> issues;
  private final List<Map<String, Object>> pullRequests;
  private final List<Map<String, Object>> runs;
  private final Map<String, List<Map<String, Object>>> jobs;
  private final Map<String, List<Map<String, Object>>> comments;
  private final Map<Long, String> logs = new LinkedHashMap<>();

  TinyProject(String name, Path folder) {
    this.name = name;
    this.folder = folder;
    this.issues = new ArrayList<>(JSON.readValue(file("issues.json"), ITEMS));
    this.pullRequests = JSON.readValue(file("pull-requests.json"), ITEMS);
    this.runs = JSON.readValue(file("runs.json"), ITEMS);
    this.jobs = JSON.readValue(file("jobs.json"), ITEMS_BY_ID);
    this.comments = JSON.readValue(file("comments.json"), ITEMS_BY_ID);
  }

  void addIssue(int number, String title, String body) {
    var issue = new LinkedHashMap<>(issues.getFirst());
    issue.putAll(Map.of("number", number, "title", title, "body", body));
    issues.addFirst(issue);
  }

  void putLog(long jobId, String text) {
    logs.put(jobId, text);
  }

  Map<String, Object> call(String tool, Map<String, Object> arguments) {
    return switch (tool) {
      case "issue_read" -> issue(arguments);
      case "list_issues" -> issueList(arguments);
      case "search_issues" -> search(issues, "issues/", arguments);
      case "pull_request_read" -> pullRequest(arguments);
      case "search_pull_requests" -> search(pullRequests, "pull/", arguments);
      case "actions_list" ->
          "list_workflow_jobs".equals(arguments.get("method"))
              ? jobList(arguments)
              : runList(arguments);
      case "get_job_logs" -> log(arguments);
      default -> TinyRepository.error("unknown tool " + tool);
    };
  }

  private Map<String, Object> issue(Map<String, Object> arguments) {
    var number = arguments.get("issue_number");
    var pull = numbered(pullRequests, number);
    if (pull != null && "get".equals(arguments.get("method"))) {
      var asIssue = new LinkedHashMap<>(read(pull, "pull/"));
      asIssue.remove("merged_at");
      return json(asIssue);
    }
    var found = numbered(issues, number);
    if (found == null) {
      return TinyRepository.error("failed to get issue: " + notFound("issues/" + number));
    }
    return json(
        "get_comments".equals(arguments.get("method"))
            ? comments.getOrDefault(number.toString(), List.of()).stream()
                .map(comment -> {
                  var full = new LinkedHashMap<>(comment);
                  full.put("user", person(comment.get("user")));
                  full.put("html_url", address("issues/" + number + "#issuecomment-1"));
                  return full;
                })
                .toList()
            : read(found, "issues/"));
  }

  private Map<String, Object> pullRequest(Map<String, Object> arguments) {
    var number = arguments.get("pullNumber");
    var found = numbered(pullRequests, number);
    if (found == null) {
      return TinyRepository.error("failed to get pull request: " + notFound("pulls/" + number));
    }
    if ("get_files".equals(arguments.get("method"))) {
      return json(
          List.of(
              Map.of(
                  "filename", "docs/adr/0001-refunds-by-hand.md",
                  "status", "added",
                  "additions", 12,
                  "deletions", 3,
                  "patch", "@@ patch of a branch @@")));
    }
    if (!"get".equals(arguments.get("method"))) {
      return json(List.of());
    }
    var full = new LinkedHashMap<>(read(found, "pull/"));
    full.put("merged", found.get("merged_at") != null);
    full.put("head", Map.of("ref", found.get("head"), "sha", TinyRepository.COMMIT));
    full.put("base", Map.of("ref", "main", "sha", TinyRepository.COMMIT));
    return json(full);
  }

  private Map<String, Object> issueList(Map<String, Object> arguments) {
    var labels = (List<?>) arguments.getOrDefault("labels", List.of());
    var state = arguments.getOrDefault("state", "").toString().toLowerCase(Locale.ROOT);
    var found =
        issues.stream()
            .filter(issue -> state.isEmpty() || state.equals(issue.get("state")))
            .filter(issue -> ((List<?>) issue.get("labels")).containsAll(labels))
            .toList();
    var from =
        arguments.containsKey("after") ? Integer.parseInt((String) arguments.get("after")) : 0;
    var to = Math.min(found.size(), from + (Integer) arguments.get("perPage"));
    return json(
        Map.of(
            "issues",
            found.subList(from, to).stream().map(issue -> only(issue, arguments)).toList(),
            "pageInfo",
            Map.of("hasNextPage", to < found.size(), "endCursor", Integer.toString(to)),
            "totalCount",
            found.size()));
  }

  private Map<String, Object> search(
      List<Map<String, Object>> all, String kind, Map<String, Object> arguments) {
    var terms = arguments.get("query").toString().split(" ");
    var found =
        all.stream()
            .filter(item -> Arrays.stream(terms).allMatch(term -> matches(item, term)))
            .map(item -> only(found(item, kind), arguments))
            .toList();
    return json(Map.of("total_count", found.size(), "incomplete_results", false, "items", found));
  }

  private Map<String, Object> found(Map<String, Object> item, String kind) {
    var full = new LinkedHashMap<>(item);
    full.put("user", person(item.get("user")));
    full.put("assignees", ((List<?>) item.get("assignees")).stream().map(this::person).toList());
    full.put(
        "labels",
        ((List<?>) item.get("labels"))
            .stream().map(label -> Map.of("name", label, "color", "a2eeef")).toList());
    full.put("html_url", address(kind + item.get("number")));
    if (item.containsKey("merged_at")) {
      var mergedAt = new LinkedHashMap<String, Object>();
      mergedAt.put("merged_at", item.get("merged_at"));
      full.put("pull_request", mergedAt);
    }
    return full;
  }

  private static boolean matches(Map<String, Object> item, String term) {
    var parts = term.split(":", 2);
    if (parts.length < 2) {
      return item.get("title")
          .toString()
          .toLowerCase(Locale.ROOT)
          .contains(term.toLowerCase(Locale.ROOT));
    }
    return switch (parts[0]) {
      case "is" ->
          "merged".equals(parts[1])
              ? item.get("merged_at") != null
              : parts[1].equals(item.get("state"));
      case "merged" -> Objects.toString(item.get("merged_at"), "").startsWith(parts[1]);
      case "closed" -> Objects.toString(item.get("closed_at"), "").startsWith(parts[1]);
      case "label" -> ((List<?>) item.get("labels")).contains(parts[1]);
      case "assignee" -> ((List<?>) item.get("assignees")).contains(parts[1]);
      default -> false;
    };
  }

  private Map<String, Object> runList(Map<String, Object> arguments) {
    var only = (Map<?, ?>) arguments.getOrDefault("workflow_runs_filter", Map.of());
    var workflow = arguments.get("resource_id");
    var ofWorkflow =
        runs.stream()
            .filter(run -> workflow == null || run.get("path").toString().endsWith("/" + workflow))
            .toList();
    if (ofWorkflow.isEmpty()) {
      return TinyRepository.error(
          "failed to list workflow runs: " + notFound("actions/workflows/" + workflow + "/runs"));
    }
    var found =
        ofWorkflow.stream()
            .filter(run ->
                !only.containsKey("branch") || only.get("branch").equals(run.get("head_branch")))
            .filter(run -> !only.containsKey("event") || only.get("event").equals(run.get("event")))
            .map(run -> {
              var full = new LinkedHashMap<>(run);
              full.put("head_commit", Map.of("message", "A long commit message"));
              full.put("actor", person("kim-ode"));
              full.put("html_url", address("actions/runs/" + run.get("id")));
              return full;
            })
            .toList();
    return json(Map.of("total_count", found.size(), "workflow_runs", found));
  }

  private Map<String, Object> jobList(Map<String, Object> arguments) {
    var run = arguments.get("resource_id").toString();
    var found = jobs.get(run);
    if (found == null) {
      return TinyRepository.error(
          "failed to list workflow jobs: " + notFound("actions/runs/" + run + "/jobs"));
    }
    var full =
        found.stream()
            .map(job -> {
              var one = new LinkedHashMap<>(job);
              one.put("run_id", Long.parseLong(run));
              one.put("status", "completed");
              one.put("html_url", address("actions/runs/" + run + "/job/" + job.get("id")));
              return one;
            })
            .toList();
    return json(Map.of("jobs", Map.of("total_count", full.size(), "jobs", full)));
  }

  private Map<String, Object> log(Map<String, Object> arguments) {
    var lines = (Integer) arguments.get("tail_lines");
    if (arguments.containsKey("job_id")) {
      var id = ((Number) arguments.get("job_id")).longValue();
      var log = log(id, lines);
      return log.containsKey("error")
          ? TinyRepository.error("failed to get job logs: " + log.get("error"))
          : json(log);
    }
    var run = arguments.get("run_id").toString();
    var failed =
        jobs.getOrDefault(run, List.of()).stream()
            .filter(job -> "failure".equals(job.get("conclusion")))
            .map(job -> {
              var log = new LinkedHashMap<>(log(((Number) job.get("id")).longValue(), lines));
              log.put("job_name", job.get("name"));
              return log;
            })
            .toList();
    return json(
        failed.isEmpty()
            ? Map.of("failed_jobs", 0, "message", "No failed jobs found in this workflow run")
            : Map.of("failed_jobs", failed.size(), "logs", failed));
  }

  private Map<String, Object> log(long id, int tail) {
    var text = logs.containsKey(id) ? logs.get(id) : savedLog(id);
    if (text.isEmpty()) {
      return Map.of(
          "job_id",
          id,
          "error",
          "failed to download log content for job " + id + ": failed to download logs: HTTP 404");
    }
    var lines = text.lines().toList();
    return Map.of(
        "job_id",
        id,
        "logs_content",
        String.join("\n", lines.subList(Math.max(0, lines.size() - tail), lines.size())),
        "original_length",
        lines.size());
  }

  private String savedLog(long id) {
    return Files.exists(folder.resolve("logs/" + id + ".txt")) ? file("logs/" + id + ".txt") : "";
  }

  private Map<String, Object> read(Map<String, Object> item, String kind) {
    var full = new LinkedHashMap<>(item);
    full.put("user", person(item.get("user")));
    full.put("html_url", address(kind + item.get("number")));
    full.put("reactions", Map.of("total_count", 0));
    return full;
  }

  private static Map<String, Object> only(Map<String, Object> item, Map<String, Object> arguments) {
    var kept = new LinkedHashMap<>(item);
    if (arguments.get("fields") instanceof List<?> fields) {
      kept.keySet().retainAll(fields);
    }
    return kept;
  }

  private Map<String, Object> person(Object login) {
    return Map.of(
        "login", login, "id", 1, "avatar_url", "https://avatars.githubusercontent.com/u/1?v=4");
  }

  private static Map<String, Object> numbered(List<Map<String, Object>> items, Object number) {
    return items.stream()
        .filter(item -> item.get("number").equals(number))
        .findFirst()
        .orElse(null);
  }

  private String address(String path) {
    return "https://github.com/" + name + "/" + path;
  }

  private String notFound(String path) {
    return "GET https://api.github.com/repos/" + name + "/" + path + ": 404 Not Found []";
  }

  private static Map<String, Object> json(Object value) {
    return TinyRepository.text(JSON.writeValueAsString(value));
  }

  private String file(String path) {
    try {
      return Files.readString(folder.resolve(path));
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
  }
}
