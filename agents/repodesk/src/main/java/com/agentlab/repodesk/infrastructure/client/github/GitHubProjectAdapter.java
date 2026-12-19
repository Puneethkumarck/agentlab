package com.agentlab.repodesk.infrastructure.client.github;

import static java.util.Objects.requireNonNullElse;

import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.exceptions.OutsideRepositoryException;
import com.agentlab.repodesk.domain.exceptions.ProjectItemNotFoundException;
import com.agentlab.repodesk.domain.project.IssueFilter;
import com.agentlab.repodesk.domain.project.IssuePart;
import com.agentlab.repodesk.domain.project.JobLog;
import com.agentlab.repodesk.domain.project.JobLogs;
import com.agentlab.repodesk.domain.project.ProjectItem;
import com.agentlab.repodesk.domain.project.ProjectPage;
import com.agentlab.repodesk.domain.project.ProjectProvider;
import com.agentlab.repodesk.domain.project.PullRequestPart;
import com.agentlab.repodesk.domain.project.RunFilter;
import com.agentlab.repodesk.domain.repository.RepositoryName;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GitHubProjectAdapter implements ProjectProvider {

  private static final String ISSUE_READ = "issue_read";
  private static final String LIST_ISSUES = "list_issues";
  private static final String PULL_REQUEST_READ = "pull_request_read";
  private static final String SEARCH = "search_pull_requests";
  private static final String SEARCH_ISSUES = "search_issues";
  private static final String ONLY_ISSUES = "is:issue -is:pr ";
  private static final String ACTIONS_LIST = "actions_list";
  private static final String JOB_LOGS = "get_job_logs";
  private static final String NOT_FOUND = "404 Not Found";
  private static final Pattern NO_LOG = Pattern.compile("\\b(?:404|410)\\b");
  private static final Pattern TIME_AND_COLOUR =
      Pattern.compile("(?m)^\\d{4}-\\d\\d-\\d\\dT[\\d:.]+Z |\\x1B\\[[\\d;]*[A-Za-z]");
  private static final List<String> FIELDS_OF_A_LISTED_ISSUE =
      List.of(
          "number", "title", "state", "user", "labels", "assignees", "created_at", "updated_at");
  private static final List<String> FIELDS_OF_A_FOUND_ISSUE =
      Stream.concat(GitHubFacts.ISSUE_IN_LIST.stream(), Stream.of("html_url")).toList();
  private static final List<String> FIELDS_OF_A_FOUND_PULL_REQUEST =
      Stream.concat(
              GitHubFacts.PULL_REQUEST_IN_LIST.stream(), Stream.of("html_url", "pull_request"))
          .toList();
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final GitHubMcpCalls calls;
  private final RepositoryName repository;
  private final RepodeskProperties properties;

  @Override
  public ProjectPage issue(int number, IssuePart part, int page) {
    var size = part == IssuePart.GET ? 1 : commentPageSize();
    var answer =
        json(
            ISSUE_READ,
            Map.of(
                "method", part.method(),
                "issue_number", number,
                "page", page,
                "perPage", size),
            "issue " + number);
    return switch (part) {
      case GET -> {
        requireOwn(answer);
        yield isPullRequest(answer)
            ? pullRequest(number, PullRequestPart.GET, 1)
            : one(issue(number), GitHubFacts.of(answer, GitHubFacts.ISSUE));
      }
      case GET_COMMENTS ->
          parts(
              answer,
              isPullRequest(answer.path(0)) ? pullRequest(number) : issue(number),
              GitHubFacts.COMMENT,
              page,
              size);
    };
  }

  @Override
  public ProjectPage issues(IssueFilter filter) {
    var arguments = new HashMap<String, Object>();
    arguments.put("perPage", pageSize());
    arguments.put("fields", FIELDS_OF_A_LISTED_ISSUE);
    put(arguments, "state", filter.state());
    put(arguments, "since", filter.since());
    put(arguments, "after", filter.after());
    if (!filter.labels().isEmpty()) {
      arguments.put("labels", filter.labels());
    }
    var answer = json(LIST_ISSUES, arguments, "such issues");
    var pageInfo = answer.path("pageInfo");
    return new ProjectPage(
        items(answer.path("issues"), this::issue, GitHubFacts.ISSUE_IN_LIST),
        answer.path("totalCount").asInt(0),
        pageInfo.path("hasNextPage").asBoolean(false)
            ? "after: " + pageInfo.path("endCursor").asString("")
            : null);
  }

  @Override
  public ProjectPage searchIssues(String query, int page) {
    var answer =
        json(
            SEARCH,
            SEARCH_ISSUES,
            Map.of(
                "query",
                ONLY_ISSUES + query,
                "page",
                page,
                "perPage",
                pageSize(),
                "fields",
                FIELDS_OF_A_FOUND_ISSUE),
            "such issues");
    return page(
        items(answer.path("items"), this::issue, GitHubFacts.ISSUE_IN_LIST),
        answer.path("total_count"),
        page);
  }

  @Override
  public ProjectPage pullRequest(int number, PullRequestPart part, int page) {
    var size =
        part == PullRequestPart.GET_REVIEWS || part == PullRequestPart.GET_COMMENTS
            ? commentPageSize()
            : pageSize();
    var answer =
        json(
            PULL_REQUEST_READ,
            Map.of("method", part.method(), "pullNumber", number, "page", page, "perPage", size),
            "pull request " + number);
    var source = pullRequest(number);
    return switch (part) {
      case GET -> {
        requireOwn(answer);
        yield one(source, GitHubFacts.of(answer, GitHubFacts.PULL_REQUEST));
      }
      case GET_FILES -> parts(answer, source, GitHubFacts.FILE, page, size);
      case GET_REVIEWS, GET_COMMENTS -> parts(answer, source, GitHubFacts.COMMENT, page, size);
    };
  }

  @Override
  public ProjectPage searchPullRequests(String query, int page) {
    var answer =
        json(
            SEARCH,
            Map.of(
                "query",
                query,
                "page",
                page,
                "perPage",
                pageSize(),
                "sort",
                "updated",
                "order",
                "desc",
                "fields",
                FIELDS_OF_A_FOUND_PULL_REQUEST),
            "such pull requests");
    var found =
        stream(answer.path("items"))
            .filter(this::isOwn)
            .map(item -> {
              var facts = GitHubFacts.of(item, GitHubFacts.PULL_REQUEST_IN_LIST);
              var mergedAt = item.path("pull_request").path("merged_at").asString("");
              facts.put("merged", !mergedAt.isEmpty());
              if (!mergedAt.isEmpty()) {
                facts.put("merged_at", mergedAt);
              }
              return new ProjectItem(pullRequest(item.path("number").asLong()), facts);
            })
            .toList();
    return page(found, answer.path("total_count"), page);
  }

  @Override
  public ProjectPage runs(@Nullable String workflow, RunFilter filter, int page) {
    var only = new HashMap<String, Object>();
    put(only, "actor", filter.actor());
    put(only, "branch", filter.branch());
    put(only, "event", filter.event());
    put(only, "status", filter.status());
    var arguments = new HashMap<String, Object>();
    arguments.put("method", "list_workflow_runs");
    arguments.put("page", page);
    arguments.put("perPage", pageSize());
    put(arguments, "resource_id", workflow);
    if (!only.isEmpty()) {
      arguments.put("workflow_runs_filter", only);
    }
    var answer = json(ACTIONS_LIST, arguments, "workflow " + requireNonNullElse(workflow, "runs"));
    return page(
        items(answer.path("workflow_runs"), this::run, GitHubFacts.RUN),
        answer.path("total_count"),
        page);
  }

  @Override
  public ProjectPage jobs(long runId, int page) {
    var answer =
        json(
                ACTIONS_LIST,
                Map.of(
                    "method",
                    "list_workflow_jobs",
                    "resource_id",
                    Long.toString(runId),
                    "page",
                    page,
                    "perPage",
                    pageSize()),
                "CI run " + runId)
            .path("jobs");
    var jobs =
        stream(answer.path("jobs"))
            .filter(this::isOwn)
            .map(job -> {
              var facts = GitHubFacts.of(job, GitHubFacts.JOB);
              facts.put("failed_steps", failedSteps(job));
              return new ProjectItem(job(runId, job.path("id").asLong()), facts);
            })
            .toList();
    return page(jobs, answer.path("total_count"), page);
  }

  @Override
  public JobLog jobLog(Source job, long jobId) {
    var result =
        calls.call(
            JOB_LOGS,
            calls.inRepository(
                Map.of("job_id", jobId, "return_content", true, "tail_lines", logLines())));
    var text = GitHubMcpCalls.text(result);
    if (!Boolean.TRUE.equals(result.isError())) {
      return log(job, GitHubMcpCalls.parsed(JOB_LOGS, () -> JSON.readTree(text)));
    }
    if (NO_LOG.matcher(text).find()) {
      return new JobLog(job, null, 0);
    }
    throw refused(JOB_LOGS, text, "job " + jobId);
  }

  @Override
  public JobLogs failedJobLogs(long runId) {
    var answer =
        json(
            JOB_LOGS,
            Map.of(
                "run_id",
                runId,
                "failed_only",
                true,
                "return_content",
                true,
                "tail_lines",
                logLines()),
            "CI run " + runId);
    var logs =
        stream(answer.path("logs"))
            .map(log -> log(job(runId, log.path("job_id").asLong()), log))
            .toList();
    return new JobLogs(run(runId), logs);
  }

  private JsonNode json(String tool, Map<String, Object> arguments, String asked) {
    return json(tool, tool, arguments, asked);
  }

  private JsonNode json(
      String tool, String nameInErrors, Map<String, Object> arguments, String asked) {
    var result = calls.call(tool, calls.inRepository(arguments));
    var text = GitHubMcpCalls.text(result);
    if (Boolean.TRUE.equals(result.isError())) {
      throw refused(nameInErrors, text, asked);
    }
    return GitHubMcpCalls.parsed(nameInErrors, () -> JSON.readTree(text));
  }

  private static RuntimeException refused(String tool, String text, String asked) {
    return text.contains(NOT_FOUND)
        ? ProjectItemNotFoundException.of(asked)
        : GitHubMcpCalls.failed(tool, text);
  }

  private static JobLog log(Source job, JsonNode log) {
    var content = log.path("logs_content");
    if (content.isString()) {
      return new JobLog(
          job,
          TIME_AND_COLOUR.matcher(content.asString()).replaceAll(""),
          log.path("original_length").asInt(0));
    }
    return new JobLog(job, null, 0);
  }

  private static List<String> failedSteps(JsonNode job) {
    return stream(job.path("steps"))
        .filter(step -> "failure".equals(step.path("conclusion").asString("")))
        .map(step -> step.path("name").asString(""))
        .toList();
  }

  private ProjectPage parts(
      JsonNode answer, Source source, List<String> fields, int page, int size) {
    var parts =
        stream(answer)
            .filter(this::isOwn)
            .map(part -> new ProjectItem(source, GitHubFacts.of(part, fields)))
            .toList();
    return new ProjectPage(parts, null, answer.size() < size ? null : nextPage(page));
  }

  private List<ProjectItem> items(
      JsonNode answer, Function<Long, Source> source, List<String> fields) {
    return stream(answer)
        .filter(this::isOwn)
        .map(item ->
            new ProjectItem(
                source.apply(item.path(item.has("number") ? "number" : "id").asLong()),
                GitHubFacts.of(item, fields)))
        .toList();
  }

  private ProjectPage page(List<ProjectItem> items, JsonNode total, int page) {
    var all = total.asInt(items.size());
    return new ProjectPage(items, all, page * pageSize() < all ? nextPage(page) : null);
  }

  private static ProjectPage one(Source source, Map<String, Object> facts) {
    return new ProjectPage(List.of(new ProjectItem(source, facts)), null, null);
  }

  private static String nextPage(int page) {
    return "page: " + (page + 1);
  }

  private static boolean isPullRequest(JsonNode item) {
    return item.path("html_url").asString("").contains("/pull/");
  }

  private void requireOwn(JsonNode item) {
    if (!isOwn(item)) {
      throw OutsideRepositoryException.onlyMainOf(repository);
    }
  }

  private boolean isOwn(JsonNode item) {
    var url = item.path("html_url").asString("");
    var own = address("");
    return url.isEmpty() || url.regionMatches(true, 0, own, 0, own.length());
  }

  private Source issue(long number) {
    return new Source("issue #" + number, address("issues/" + number));
  }

  private Source pullRequest(long number) {
    return new Source("pull request #" + number, address("pull/" + number));
  }

  private Source run(long id) {
    return new Source("CI run " + id, address("actions/runs/" + id));
  }

  private Source job(long runId, long id) {
    return new Source("CI job " + id, address("actions/runs/" + runId + "/job/" + id));
  }

  private String address(String path) {
    return "https://github.com/" + repository + "/" + path;
  }

  private int pageSize() {
    return properties.tools().listPageSize();
  }

  private int commentPageSize() {
    return properties.tools().commentPageSize();
  }

  private int logLines() {
    return properties.tools().logLines();
  }

  private static Stream<JsonNode> stream(JsonNode array) {
    return StreamSupport.stream(array.spliterator(), false);
  }

  private static void put(Map<String, Object> arguments, String name, @Nullable String value) {
    if (value != null && !value.isBlank()) {
      arguments.put(name, value);
    }
  }
}
