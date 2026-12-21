package com.agentlab.repodesk.domain.project;

import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.repodesk.domain.repository.RepositoryScope;
import com.agentlab.repodesk.domain.repository.SearchRequest;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProjectLookup {

  private static final Pattern JOB_ADDRESS =
      Pattern.compile("https://github\\.com/[^/]+/[^/]+/actions/runs/\\d+/job/(\\d+)");
  private static final Pattern RUN_ID = Pattern.compile("[1-9]\\d{0,17}");
  private static final Pattern WORKFLOW = Pattern.compile("\\w[\\w-]*(?:\\.[\\w-]+)*");

  private final RepositoryScope scope;
  private final ProjectProvider provider;

  public ProjectPage issue(IssueReadRequest request) {
    scope.requireOwn(request.owner(), request.repo());
    var part = IssuePart.of(request.method());
    return provider.issue(
        (int) positive("issue_number", request.issueNumber()), part, scope.page(request.page()));
  }

  public ProjectPage issues(IssueListRequest request) {
    scope.requireOwn(request.owner(), request.repo());
    return provider.issues(
        new IssueFilter(
            request.state(),
            Objects.requireNonNullElse(request.labels(), List.of()),
            request.since(),
            request.after()));
  }

  public ProjectPage searchIssues(SearchRequest request) {
    scope.requireOwn(request.owner(), request.repo());
    return provider.searchIssues(scope.query(request.query()), scope.page(request.page()));
  }

  public ProjectPage pullRequest(PullRequestReadRequest request) {
    scope.requireOwn(request.owner(), request.repo());
    var part = PullRequestPart.of(request.method());
    return provider.pullRequest(
        (int) positive("pullNumber", request.pullNumber()), part, scope.page(request.page()));
  }

  public ProjectPage searchPullRequests(SearchRequest request) {
    scope.requireOwn(request.owner(), request.repo());
    return provider.searchPullRequests(scope.query(request.query()), scope.page(request.page()));
  }

  public ProjectPage runs(RunsRequest request) {
    scope.requireOwn(request.owner(), request.repo());
    var page = scope.page(request.page());
    var id = request.resourceId();
    return switch (RunsPart.of(request.method())) {
      case LIST_WORKFLOW_RUNS ->
          provider.runs(
              workflow(id),
              Objects.requireNonNullElse(request.workflowRunsFilter(), RunFilter.NONE),
              page);
      case LIST_WORKFLOW_JOBS -> provider.jobs(runId(id), page);
    };
  }

  public JobLogs jobLogs(JobLogsRequest request, List<Source> read) {
    scope.requireOwn(request.owner(), request.repo());
    var asked = request.jobId();
    if (asked == null) {
      return provider.failedJobLogs(positive("run_id", request.runId()));
    }
    var jobId = positive("job_id", asked);
    var job =
        read.stream()
            .filter(source -> isJob(source, jobId))
            .findFirst()
            .orElseThrow(() ->
                InvalidToolArgumentException.because(
                    "Job " + jobId + " was not listed; list the jobs of its run first"));
    return new JobLogs(null, List.of(provider.jobLog(job, jobId)));
  }

  private static boolean isJob(Source source, long jobId) {
    var job = JOB_ADDRESS.matcher(source.url());
    return job.matches() && job.group(1).equals(Long.toString(jobId));
  }

  private static @Nullable String workflow(@Nullable String id) {
    if (id == null || id.isBlank()) {
      return null;
    }
    if (!WORKFLOW.matcher(id).matches()) {
      throw InvalidToolArgumentException.because(
          "The workflow is a file name such as check.yml, or its ID");
    }
    return id;
  }

  private static long runId(@Nullable String id) {
    if (id == null || !RUN_ID.matcher(id).matches()) {
      throw InvalidToolArgumentException.because("The resource_id is the ID of a run");
    }
    return Long.parseLong(id);
  }

  private static long positive(String name, @Nullable Number number) {
    if (number == null || number.longValue() < 1) {
      throw InvalidToolArgumentException.because("The " + name + " is missing or not positive");
    }
    return number.longValue();
  }
}
