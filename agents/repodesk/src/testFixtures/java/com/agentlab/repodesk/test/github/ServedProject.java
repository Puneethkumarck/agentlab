package com.agentlab.repodesk.test.github;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

final class ServedProject {

  private final String name;
  private final ProjectData data;
  private final List<Map<String, Object>> issues;
  private final Map<String, String> logs;

  ServedProject(RepositoryCopy copy) {
    this.name = copy.repository();
    this.data = copy.project();
    this.issues = new ArrayList<>(data.issues());
    this.logs = new LinkedHashMap<>(data.logs());
  }

  void addIssue(int number, String title, String body) {
    var issue = new LinkedHashMap<>(issues.getFirst());
    issue.putAll(
        Map.of(
            "number", number,
            "title", title,
            "body", body,
            "html_url", address("issues/" + number)));
    issues.addFirst(issue);
  }

  void putLog(long jobId, String text) {
    logs.put(Long.toString(jobId), text);
  }

  Map<String, Object> call(String tool, Map<String, Object> arguments) {
    return switch (tool) {
      case "issue_read" -> issue(arguments);
      case "list_issues" -> issueList(arguments);
      case "search_issues" -> search(hasWords(arguments) ? List.of() : issues, false, arguments);
      case "pull_request_read" -> pullRequest(arguments);
      case "search_pull_requests" ->
          excludesPullRequests(arguments)
              ? search(issues, false, arguments)
              : search(data.pullRequests(), true, arguments);
      case "actions_list" -> actions(arguments);
      case "get_job_logs" -> log(arguments);
      default -> McpResults.error("unknown tool \"" + tool + "\"");
    };
  }

  private static boolean hasWords(Map<String, Object> arguments) {
    return !SearchQuery.ofProse(arguments.get("query").toString()).phrases().isEmpty();
  }

  private static boolean excludesPullRequests(Map<String, Object> arguments) {
    return SearchQuery.ofProse(arguments.get("query").toString())
        .qualifiers()
        .contains(new SearchQuery.Qualifier("is", "pr", true));
  }

  private Map<String, Object> issue(Map<String, Object> arguments) {
    var number = arguments.get("issue_number").toString();
    var pull = item(data.pullRequests(), "number", number);
    var found = pull == null ? item(issues, "number", number) : asIssue(pull);
    if (found == null) {
      return McpResults.error("failed to get issue: " + notFound("issues/" + number));
    }
    return switch (Objects.toString(arguments.get("method"))) {
      case "get" -> McpResults.json(found);
      case "get_comments" -> part(data.comments(), number, arguments);
      default -> unknownMethod(arguments);
    };
  }

  private static Map<String, Object> asIssue(Map<String, Object> pull) {
    var issue = new LinkedHashMap<>(pull);
    List.of(
            "merged",
            "merged_at",
            "merged_by",
            "mergeable_state",
            "auto_merge",
            "draft",
            "head",
            "base",
            "commits",
            "additions",
            "deletions",
            "changed_files")
        .forEach(issue.keySet()::remove);
    return issue;
  }

  private Map<String, Object> pullRequest(Map<String, Object> arguments) {
    var number = arguments.get("pullNumber").toString();
    var found = item(data.pullRequests(), "number", number);
    if (found == null) {
      return McpResults.error("failed to get pull request: " + notFound("pulls/" + number));
    }
    return switch (Objects.toString(arguments.get("method"))) {
      case "get" -> McpResults.json(found);
      case "get_files" -> part(data.changedFiles(), number, arguments);
      case "get_reviews" -> part(data.reviews(), number, arguments);
      case "get_comments" -> part(data.comments(), number, arguments);
      default -> unknownMethod(arguments);
    };
  }

  private Map<String, Object> issueList(Map<String, Object> arguments) {
    var labels = (List<?>) arguments.getOrDefault("labels", List.of());
    var state = arguments.getOrDefault("state", "").toString();
    var since = arguments.getOrDefault("since", "").toString();
    var found =
        issues.stream()
            .filter(issue -> state.isEmpty() || state.equalsIgnoreCase(text(issue, "state")))
            .filter(issue ->
                labels.isEmpty()
                    || ((List<?>) issue.getOrDefault("labels", List.of()))
                        .stream().anyMatch(labels::contains))
            .filter(issue -> text(issue, "updated_at").compareTo(since) >= 0)
            .sorted(order(arguments))
            .toList();
    var after = arguments.getOrDefault("after", "0").toString();
    if (!after.matches("\\d{1,6}")) {
      return McpResults.error(
          "failed to list issues: `" + after + "` does not appear to be a valid cursor.");
    }
    var from = Math.min(found.size(), Integer.parseInt(after));
    var to = Math.min(found.size(), from + McpResults.number(arguments, "perPage", 30));
    return McpResults.json(
        Map.of(
            "issues",
            found.subList(from, to).stream().map(issue -> listed(issue, arguments)).toList(),
            "pageInfo",
            Map.of("hasNextPage", to < found.size(), "endCursor", Integer.toString(to)),
            "totalCount",
            found.size()));
  }

  private static Comparator<Map<String, Object>> order(Map<String, Object> arguments) {
    var field = "UPDATED_AT".equals(arguments.get("orderBy")) ? "updated_at" : "created_at";
    var oldestFirst = Comparator.comparing((Map<String, Object> issue) -> text(issue, field));
    return "ASC".equals(arguments.get("direction")) ? oldestFirst : oldestFirst.reversed();
  }

  private static Map<String, Object> listed(
      Map<String, Object> issue, Map<String, Object> arguments) {
    var listed = new LinkedHashMap<>(issue);
    listed.put("state", text(issue, "state").toUpperCase(Locale.ROOT));
    listed.put("user", Map.of("login", login(issue)));
    listed
        .keySet()
        .retainAll(
            List.of(
                "number",
                "title",
                "body",
                "state",
                "user",
                "labels",
                "assignees",
                "comments",
                "created_at",
                "updated_at"));
    return McpResults.only(listed, arguments);
  }

  private Map<String, Object> search(
      List<Map<String, Object>> items, boolean ofPullRequests, Map<String, Object> arguments) {
    var search =
        new ProjectSearch(
            name,
            ofPullRequests,
            item -> data.comments().getOrDefault(item.get("number").toString(), List.of()));
    var found = search.find(items, arguments);
    return McpResults.json(
        Map.of(
            "total_count",
            found.size(),
            "incomplete_results",
            false,
            "items",
            McpResults.page(found, arguments).stream()
                .map(item -> McpResults.only(found(item, ofPullRequests), arguments))
                .toList()));
  }

  private Map<String, Object> found(Map<String, Object> item, boolean isPullRequest) {
    var found = new LinkedHashMap<>(item);
    found.put("labels", each(item.get("labels"), "name"));
    found.put("assignees", each(item.get("assignees"), "login"));
    found.put("repository_url", "https://api.github.com/repos/" + name);
    if (item.get("milestone") != null) {
      found.put("milestone", Map.of("title", item.get("milestone")));
    }
    if (isPullRequest) {
      var pull = new LinkedHashMap<String, Object>();
      pull.put("html_url", item.get("html_url"));
      pull.put("merged_at", item.get("merged_at"));
      found.put("pull_request", pull);
      List.of("merged", "merged_at", "merged_by", "head", "base").forEach(found.keySet()::remove);
    }
    return found;
  }

  private static List<Map<String, Object>> each(Object names, String field) {
    return names instanceof List<?> list
        ? list.stream().map(one -> Map.<String, Object>of(field, one)).toList()
        : List.of();
  }

  private Map<String, Object> actions(Map<String, Object> arguments) {
    return switch (Objects.toString(arguments.get("method"))) {
      case "list_workflow_runs" -> runList(arguments);
      case "list_workflow_jobs" -> jobList(arguments);
      default -> unknownMethod(arguments);
    };
  }

  private Map<String, Object> runList(Map<String, Object> arguments) {
    var only = (Map<?, ?>) arguments.getOrDefault("workflow_runs_filter", Map.of());
    var workflow = arguments.get("resource_id");
    var ofWorkflow =
        data.runs().stream()
            .filter(run ->
                workflow == null
                    || text(run, "path").endsWith("/" + workflow)
                    || workflow.equals(text(run, "workflow_id")))
            .toList();
    if (ofWorkflow.isEmpty()) {
      return McpResults.error(
          "failed to list workflow runs: " + notFound("actions/workflows/" + workflow + "/runs"));
    }
    var found = ofWorkflow.stream().filter(run -> fits(run, only)).toList();
    return McpResults.json(
        Map.of("total_count", found.size(), "workflow_runs", McpResults.page(found, arguments)));
  }

  private static boolean fits(Map<String, Object> run, Map<?, ?> only) {
    return only.entrySet().stream()
        .allMatch(wanted ->
            switch (wanted.getKey().toString()) {
              case "branch" -> wanted.getValue().equals(run.get("head_branch"));
              case "event" -> wanted.getValue().equals(run.get("event"));
              case "status" ->
                  wanted.getValue().equals(run.get("status"))
                      || wanted.getValue().equals(run.get("conclusion"));
              case "actor" ->
                  run.get("actor") instanceof Map<?, ?> actor
                      && wanted.getValue().toString().equalsIgnoreCase(text(actor, "login"));
              default -> throw new UnknownQualifierException(wanted.getKey().toString());
            });
  }

  private Map<String, Object> jobList(Map<String, Object> arguments) {
    var run = arguments.get("resource_id").toString();
    var found = data.jobs().get(run);
    if (found == null) {
      return McpResults.error(
          "failed to list workflow jobs: " + notFound("actions/runs/" + run + "/jobs"));
    }
    return McpResults.json(
        Map.of(
            "jobs",
            Map.of("total_count", found.size(), "jobs", McpResults.page(found, arguments))));
  }

  private Map<String, Object> log(Map<String, Object> arguments) {
    var tail = McpResults.number(arguments, "tail_lines", 500);
    if (arguments.containsKey("job_id")) {
      var log = log(arguments.get("job_id").toString(), tail);
      return log.containsKey("error")
          ? McpResults.error("failed to get job logs: " + log.get("error"))
          : McpResults.json(log);
    }
    var run = arguments.get("run_id").toString();
    var jobs = data.jobs().getOrDefault(run, List.of());
    var failed =
        jobs.stream()
            .filter(job -> "failure".equals(job.get("conclusion")))
            .map(job -> {
              var log = new LinkedHashMap<>(log(job.get("id").toString(), tail));
              log.put("job_name", job.get("name"));
              return log;
            })
            .toList();
    return McpResults.json(
        failed.isEmpty()
            ? Map.of(
                "failed_jobs",
                0,
                "message",
                "No failed jobs found in this workflow run",
                "run_id",
                Long.valueOf(run),
                "total_jobs",
                jobs.size())
            : Map.of(
                "failed_jobs",
                failed.size(),
                "logs",
                failed,
                "message",
                "Retrieved logs for " + failed.size() + " failed jobs",
                "run_id",
                Long.valueOf(run),
                "total_jobs",
                jobs.size()));
  }

  private Map<String, Object> log(String id, int tail) {
    var text = logs.get(id);
    if (text == null) {
      var reason =
          leftOut(id)
              ? "no log was kept of this job, because it did not fail"
              : "failed to download logs: HTTP 404";
      return Map.of(
          "job_id",
          Long.valueOf(id),
          "error",
          "failed to download log content for job " + id + ": " + reason);
    }
    var lines = text.lines().toList();
    return Map.of(
        "job_id",
        Long.valueOf(id),
        "logs_content",
        String.join("\n", lines.subList(Math.max(0, lines.size() - tail), lines.size())),
        "original_length",
        lines.size());
  }

  private boolean leftOut(String id) {
    return data.jobs().values().stream()
        .flatMap(List::stream)
        .filter(job -> id.equals(text(job, "id")))
        .anyMatch(job -> !LoggedJobs.holds(job));
  }

  private static Map<String, Object> part(
      Map<String, List<Map<String, Object>>> parts, String number, Map<String, Object> arguments) {
    return McpResults.json(McpResults.page(parts.getOrDefault(number, List.of()), arguments));
  }

  private static Map<String, Object> unknownMethod(Map<String, Object> arguments) {
    return McpResults.error("unknown method: " + arguments.get("method"));
  }

  private static Map<String, Object> item(
      List<Map<String, Object>> items, String field, String value) {
    return items.stream().filter(item -> value.equals(text(item, field))).findFirst().orElse(null);
  }

  private static String login(Map<String, Object> item) {
    return text((Map<?, ?>) item.get("user"), "login");
  }

  private static String text(Map<?, ?> item, String field) {
    return Objects.toString(item.get(field), "");
  }

  private String address(String path) {
    return "https://github.com/" + name + "/" + path;
  }

  private String notFound(String path) {
    return "GET https://api.github.com/repos/" + name + "/" + path + ": 404 Not Found []";
  }
}
