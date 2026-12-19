package com.agentlab.repodesk.test.frozen;

import com.agentlab.repodesk.test.github.LoggedJobs;
import com.agentlab.repodesk.test.github.ProjectData;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.EmbeddedResource;
import io.modelcontextprotocol.spec.McpSchema.Implementation;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

final class GitHubReader implements AutoCloseable {

  private static final int PAGE = 100;
  private static final int LOG_LINES = 5_000;
  private static final int AT_ONCE = 6;
  private static final int NEWER_NUMBERS = 3;
  private static final Pattern NO_LOG = Pattern.compile("HTTP (?:404|410)\\b");
  private static final Pattern COMMIT = Pattern.compile("/sha/([0-9a-f]{40})/contents/");
  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final TypeReference<Map<String, Object>> ITEM = new TypeReference<>() {};
  private static final TypeReference<List<Map<String, Object>>> ITEMS = new TypeReference<>() {};

  record Index(
      List<Map<String, Object>> issues,
      List<Map<String, Object>> pullRequests,
      List<Map<String, Object>> runs) {}

  private final McpSyncClient client;
  private final Map<String, Object> repository;

  GitHubReader(String url, String token, String repository) {
    var parts = repository.split("/", 2);
    this.repository = Map.of("owner", parts[0], "repo", parts[1]);
    this.client =
        McpClient.sync(
                HttpClientStreamableHttpTransport.builder(url)
                    .endpoint("/")
                    .addHttpRequestCustomizer((request, method, endpoint, body, context) ->
                        request.header("Authorization", "Bearer " + token))
                    .build())
            .clientInfo(Implementation.builder("agentlab-repodesk-frozen-copy", "1").build())
            .requestTimeout(Duration.ofSeconds(60))
            .build();
  }

  @Override
  public void close() {
    client.close();
  }

  String commitOf(String path) {
    var result = answered("get_file_contents", Map.of("path", path, "ref", "refs/heads/main"));
    return result.content().stream()
        .filter(EmbeddedResource.class::isInstance)
        .map(content -> COMMIT.matcher(((EmbeddedResource) content).resource().uri()))
        .filter(uri -> uri.find())
        .map(uri -> uri.group(1))
        .findFirst()
        .orElseThrow(() -> new CopyFailedException("GitHub gave no commit for " + path));
  }

  Index index() {
    var issues = issues();
    var pullRequests = pullRequests();
    pullRequests.addAll(missedBySearch(numbers(issues), numbers(pullRequests)));
    return new Index(
        issues,
        pullRequests,
        pages(page -> {
          var answer =
              item(
                  "actions_list",
                  Map.of("method", "list_workflow_runs", "page", page, "perPage", PAGE));
          return listIn(answer, "workflow_runs");
        }));
  }

  private List<Map<String, Object>> pullRequests() {
    return pages(page -> {
      var answer =
          item(
              "search_pull_requests",
              Map.of(
                  "query",
                  "is:pr",
                  "page",
                  page,
                  "perPage",
                  PAGE,
                  "sort",
                  "created",
                  "order",
                  "desc",
                  "fields",
                  List.of("number", "updated_at", "comments")));
      return listIn(answer, "items");
    });
  }

  ProjectData project(Index index) {
    var issueNumbers = numbers(index.issues());
    var pullNumbers = numbers(index.pullRequests());
    var commented = new ArrayList<>(pullNumbers);
    index.issues().stream()
        .filter(issue -> !Objects.equals(issue.get("comments"), 0))
        .forEach(issue -> commented.add(number(issue, "number")));
    var runs = index.runs();
    var jobs = each(runs.stream().map(run -> number(run, "id")).toList(), this::jobs);
    var logged =
        jobs.values().stream()
            .flatMap(List::stream)
            .filter(LoggedJobs::holds)
            .map(job -> number(job, "id"))
            .toList();
    var logs = new TreeMap<String, String>();
    each(logged, this::log)
        .forEach((id, log) -> {
          if (!log.isEmpty()) {
            logs.put(id, log);
          }
        });
    return new ProjectData(
        List.copyOf(
            each(
                    issueNumbers,
                    number -> item("issue_read", Map.of("method", "get", "issue_number", number)))
                .values()),
        List.copyOf(each(pullNumbers, this::pullRequest).values()),
        filled(
            each(commented, number -> parts("issue_read", "issue_number", number, "get_comments"))),
        filled(each(pullNumbers, this::changedFiles)),
        filled(
            each(
                pullNumbers,
                number -> parts("pull_request_read", "pullNumber", number, "get_reviews"))),
        runs,
        jobs,
        logs);
  }

  private List<Map<String, Object>> issues() {
    var issues = new ArrayList<Map<String, Object>>();
    var arguments = new HashMap<String, Object>();
    arguments.put("perPage", PAGE);
    arguments.put("fields", List.of("number", "updated_at", "comments"));
    for (var more = true; more; ) {
      var answer = item("list_issues", arguments);
      issues.addAll(listIn(answer, "issues"));
      var page = (Map<?, ?>) answer.get("pageInfo");
      more = Boolean.TRUE.equals(page.get("hasNextPage"));
      arguments.put("after", Objects.toString(page.get("endCursor"), ""));
    }
    return issues;
  }

  private List<Map<String, Object>> missedBySearch(
      Collection<Long> issues, Collection<Long> pullRequests) {
    var newest =
        LongStream.concat(
                issues.stream().mapToLong(Long::longValue),
                pullRequests.stream().mapToLong(Long::longValue))
            .max()
            .orElse(0);
    return LongStream.rangeClosed(1, newest + NEWER_NUMBERS)
        .boxed()
        .filter(number -> !issues.contains(number) && !pullRequests.contains(number))
        .flatMap(number -> pullRequestIfAny(number).stream())
        .toList();
  }

  private Optional<Map<String, Object>> pullRequestIfAny(long number) {
    var result = call("pull_request_read", pullRequestCall(number));
    var text = text(result);
    if (!isError(result)) {
      var pull = JSON.readValue(text, ITEM);
      return Optional.of(Map.of("number", number, "updated_at", pull.get("updated_at")));
    }
    if (text.contains("404 Not Found")) {
      return Optional.empty();
    }
    throw new CopyFailedException(
        "GitHub answered pull_request_read for number " + number + " with an error: " + text);
  }

  private Map<String, Object> pullRequest(long number) {
    return item("pull_request_read", pullRequestCall(number));
  }

  private static Map<String, Object> pullRequestCall(long number) {
    return Map.of("method", "get", "pullNumber", number);
  }

  private List<Map<String, Object>> changedFiles(long number) {
    return parts("pull_request_read", "pullNumber", number, "get_files").stream()
        .map(file -> {
          Map<String, Object> kept = new LinkedHashMap<>(file);
          kept.remove("patch");
          return kept;
        })
        .toList();
  }

  private List<Map<String, Object>> parts(String tool, String key, long number, String method) {
    return pages(page ->
        JSON.readValue(
            text(
                answered(
                    tool, Map.of("method", method, key, number, "page", page, "perPage", PAGE))),
            ITEMS));
  }

  private List<Map<String, Object>> jobs(long run) {
    return pages(page -> {
      var answer =
          item(
              "actions_list",
              Map.of(
                  "method",
                  "list_workflow_jobs",
                  "resource_id",
                  Long.toString(run),
                  "page",
                  page,
                  "perPage",
                  PAGE));
      return listIn(JSON.convertValue(answer.get("jobs"), ITEM), "jobs");
    });
  }

  private String log(long job) {
    var result =
        call(
            "get_job_logs", Map.of("job_id", job, "return_content", true, "tail_lines", LOG_LINES));
    var text = text(result);
    if (!isError(result)) {
      var log = JSON.readValue(text, ITEM);
      if (log.get("original_length") instanceof Number lines && lines.intValue() > LOG_LINES) {
        throw new CopyFailedException("the log of job " + job + " is longer than is read");
      }
      return Objects.toString(log.get("logs_content"), "");
    }
    if (NO_LOG.matcher(text).find()) {
      return "";
    }
    throw new CopyFailedException("GitHub gave no answer about the log of job " + job);
  }

  private static List<Map<String, Object>> pages(
      Function<Integer, List<Map<String, Object>>> read) {
    var all = new ArrayList<Map<String, Object>>();
    for (var page = 1; ; page++) {
      var items = read.apply(page);
      all.addAll(items);
      if (items.size() < PAGE) {
        return all;
      }
    }
  }

  private static <T> Map<String, T> each(Collection<Long> ids, Function<Long, T> read) {
    try (var threads = Executors.newFixedThreadPool(AT_ONCE)) {
      var started = new LinkedHashMap<String, Future<T>>();
      ids.forEach(id -> started.put(id.toString(), threads.submit(() -> read.apply(id))));
      var all = new LinkedHashMap<String, T>();
      for (var one : started.entrySet()) {
        all.put(one.getKey(), one.getValue().get());
      }
      return all;
    } catch (ExecutionException failure) {
      throw new CopyFailedException(
          Objects.requireNonNullElse(failure.getCause().getMessage(), "GitHub could not be read"),
          failure);
    } catch (InterruptedException stopped) {
      Thread.currentThread().interrupt();
      throw new CopyFailedException("stopped while reading", stopped);
    }
  }

  private static <T> Map<String, List<T>> filled(Map<String, List<T>> parts) {
    var filled = new LinkedHashMap<>(parts);
    filled.values().removeIf(List::isEmpty);
    return filled;
  }

  private static List<Long> numbers(List<Map<String, Object>> items) {
    return items.stream().map(item -> number(item, "number")).toList();
  }

  private static long number(Map<String, Object> item, String field) {
    return ((Number) item.get(field)).longValue();
  }

  private static List<Map<String, Object>> listIn(Map<String, Object> answer, String field) {
    return JSON.convertValue(Objects.requireNonNullElse(answer.get(field), List.of()), ITEMS);
  }

  private Map<String, Object> item(String tool, Map<String, Object> arguments) {
    return JSON.readValue(text(answered(tool, arguments)), ITEM);
  }

  private CallToolResult answered(String tool, Map<String, Object> arguments) {
    var result = call(tool, arguments);
    if (isError(result)) {
      throw new CopyFailedException(
          "GitHub answered " + tool + " " + arguments + " with an error: " + text(result));
    }
    return result;
  }

  private CallToolResult call(String tool, Map<String, Object> arguments) {
    var all = new HashMap<>(arguments);
    all.putAll(repository);
    try {
      return client.callTool(CallToolRequest.builder(tool).arguments(all).build());
    } catch (RuntimeException failure) {
      throw new CopyFailedException("GitHub's MCP server failed at " + tool, failure);
    }
  }

  private static boolean isError(CallToolResult result) {
    return Boolean.TRUE.equals(result.isError());
  }

  private static String text(CallToolResult result) {
    return result.content().stream()
        .filter(TextContent.class::isInstance)
        .map(content -> ((TextContent) content).text())
        .collect(Collectors.joining("\n"));
  }
}
