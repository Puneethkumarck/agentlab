package com.agentlab.repodesk.infrastructure.engine;

import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.answer.RunSources;
import com.agentlab.repodesk.domain.project.IssueListRequest;
import com.agentlab.repodesk.domain.project.IssuePart;
import com.agentlab.repodesk.domain.project.IssueReadRequest;
import com.agentlab.repodesk.domain.project.JobLog;
import com.agentlab.repodesk.domain.project.JobLogsRequest;
import com.agentlab.repodesk.domain.project.ProjectItem;
import com.agentlab.repodesk.domain.project.ProjectLookup;
import com.agentlab.repodesk.domain.project.ProjectPage;
import com.agentlab.repodesk.domain.project.PullRequestPart;
import com.agentlab.repodesk.domain.project.PullRequestReadRequest;
import com.agentlab.repodesk.domain.project.RunsPart;
import com.agentlab.repodesk.domain.project.RunsRequest;
import com.agentlab.repodesk.domain.project.ShownPage;
import com.agentlab.repodesk.domain.repository.CappedText;
import com.agentlab.repodesk.domain.repository.SearchRequest;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProjectTools {

  private static final int CHARS_AROUND_A_RESULT = 300;
  private static final int CHARS_AROUND_A_LOG = 120;
  private static final String NO_LOG =
      "GitHub gave no log for this job. If it failed, the reason cannot be seen from here.";
  private static final String NO_FAILED_JOB =
      "No job of this run failed. If the run itself failed, the reason cannot be seen from here.";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final ProjectLookup lookup;
  private final RepodeskProperties properties;

  List<ToolCallback> callbacks() {
    return List.of(
        listing("issue_read", IssuePart.methods(), IssueReadRequest.class, lookup::issue),
        listing("list_issues", List.of(), IssueListRequest.class, lookup::issues),
        listing("search_issues", List.of(), SearchRequest.class, lookup::searchIssues),
        listing(
            "pull_request_read",
            PullRequestPart.methods(),
            PullRequestReadRequest.class,
            lookup::pullRequest),
        listing("search_pull_requests", List.of(), SearchRequest.class, lookup::searchPullRequests),
        listing("actions_list", RunsPart.methods(), RunsRequest.class, lookup::runs),
        new RepositoryTool<>(
            GitHubToolDefinitions.of("get_job_logs"), JobLogsRequest.class, this::logs));
  }

  private <A> ToolCallback listing(
      String tool, List<String> methods, Class<A> arguments, Function<A, ProjectPage> read) {
    return new RepositoryTool<>(
        GitHubToolDefinitions.of(tool, methods),
        arguments,
        (request, run) -> listed(read.apply(request), run.sources()));
  }

  private ProjectToolResult listed(ProjectPage page, RunSources sources) {
    var shown =
        ShownPage.of(
            page, properties.tools().resultMaxChars() - CHARS_AROUND_A_RESULT, ProjectTools::size);
    return new ProjectToolResult(
        page.total(),
        shown.items().stream().map(item -> cited(item, sources)).toList(),
        page.next(),
        shown.cut(),
        null);
  }

  private ProjectToolResult logs(JobLogsRequest request, AnswerRunContext run) {
    var found = lookup.jobLogs(request, run.sources().all());
    var logs = found.logs();
    var share =
        (properties.tools().resultMaxChars() - CHARS_AROUND_A_RESULT) / Math.max(1, logs.size())
            - CHARS_AROUND_A_LOG;
    var items = new ArrayList<Map<String, Object>>();
    if (found.run() != null) {
      items.add(cited(new ProjectItem(found.run(), Map.of()), run.sources()));
    }
    logs.stream()
        .map(log -> cited(new ProjectItem(log.source(), facts(log, share)), run.sources()))
        .forEach(items::add);
    return new ProjectToolResult(null, items, null, null, logs.isEmpty() ? NO_FAILED_JOB : null);
  }

  private static Map<String, Object> facts(JobLog log, int share) {
    var text = log.text();
    if (text == null) {
      return Map.of("no_log", NO_LOG);
    }
    var capped = CappedText.fitted(text, Math.max(1, share), ProjectTools::size, CappedText::endOf);
    var facts = new LinkedHashMap<String, Object>();
    facts.put("log", capped.text());
    var lines = capped.text().lines().count();
    if (capped.cut() || lines < log.totalLines()) {
      facts.put(
          "cut",
          "Cut: these are the last %d of the log's %d lines.".formatted(lines, log.totalLines()));
    }
    return facts;
  }

  private static Map<String, Object> cited(ProjectItem item, RunSources sources) {
    var cited = new LinkedHashMap<String, Object>();
    cited.put("source", sources.add(item.source()));
    cited.put("what", item.source().path());
    cited.putAll(item.facts());
    return cited;
  }

  private static int size(Object value) {
    return JSON.writeValueAsString(value).length();
  }
}
