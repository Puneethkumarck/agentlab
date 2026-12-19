package com.agentlab.repodesk.infrastructure.engine;

import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.answer.RunSources;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.project.IssueListRequest;
import com.agentlab.repodesk.domain.project.IssuePart;
import com.agentlab.repodesk.domain.project.IssueReadRequest;
import com.agentlab.repodesk.domain.project.JobLog;
import com.agentlab.repodesk.domain.project.JobLogsRequest;
import com.agentlab.repodesk.domain.project.ProjectLookup;
import com.agentlab.repodesk.domain.project.ProjectPage;
import com.agentlab.repodesk.domain.project.PullRequestPart;
import com.agentlab.repodesk.domain.project.PullRequestReadRequest;
import com.agentlab.repodesk.domain.project.RunsPart;
import com.agentlab.repodesk.domain.project.RunsRequest;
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

  private static final String BODY = "body";
  private static final String NO_LOG =
      "GitHub has no log for this job. Why it failed cannot be seen from here.";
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
    var shown = new ArrayList<Map<String, Object>>();
    var left = maxChars();
    String cut = null;
    for (var item : page.items()) {
      var facts = item.facts();
      var size = size(facts);
      if (size > left && shown.isEmpty() && facts.get(BODY) instanceof String body) {
        var capped = CappedText.of(body, Math.max(1, left - (size - size(body))));
        facts = with(facts, BODY, capped.text());
        cut =
            "Cut: the first body shows %d of %d characters."
                .formatted(capped.text().length(), capped.fullLength());
        size = left;
      }
      if (size > left) {
        break;
      }
      left -= size;
      shown.add(cited(item.source(), facts, sources));
    }
    if (shown.size() < page.items().size()) {
      cut =
          (cut == null ? "" : cut + " ")
              + "Cut: the first %d of the %d items on this page."
                  .formatted(shown.size(), page.items().size());
    }
    return new ProjectToolResult(page.total(), shown, page.next(), cut);
  }

  private ProjectToolResult logs(JobLogsRequest request, AnswerRunContext run) {
    var logs = lookup.jobLogs(request, run.sources().all());
    var share = maxChars() / Math.max(1, logs.size());
    return new ProjectToolResult(
        logs.size(),
        logs.stream().map(log -> cited(log.source(), facts(log, share), run.sources())).toList(),
        null,
        null);
  }

  private static Map<String, Object> facts(JobLog log, int share) {
    var text = log.text();
    if (text == null) {
      return Map.of("no_log", NO_LOG);
    }
    var capped = CappedText.endOf(text, share);
    var lines = capped.text().lines().count();
    return lines < log.totalLines() || capped.cut()
        ? with(
            Map.of("log", capped.text()),
            "cut",
            "Cut: these are the last %d of the log's %d lines.".formatted(lines, log.totalLines()))
        : Map.of("log", capped.text());
  }

  private static Map<String, Object> cited(
      Source source, Map<String, Object> facts, RunSources sources) {
    var item = new LinkedHashMap<String, Object>();
    item.put("source", sources.add(source));
    item.put("what", source.path());
    item.putAll(facts);
    return item;
  }

  private static Map<String, Object> with(Map<String, Object> facts, String name, Object value) {
    var changed = new LinkedHashMap<>(facts);
    changed.put(name, value);
    return changed;
  }

  private static int size(Object value) {
    return JSON.writeValueAsString(value).length();
  }

  private int maxChars() {
    return properties.tools().resultMaxChars();
  }
}
