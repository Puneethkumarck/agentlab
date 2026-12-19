package com.agentlab.repodesk.domain.project;

import com.agentlab.repodesk.domain.answer.Source;

import java.util.List;

import org.jspecify.annotations.Nullable;

public interface ProjectProvider {

  ProjectPage issue(int number, IssuePart part, int page);

  ProjectPage issues(IssueFilter filter);

  ProjectPage searchIssues(String query, int page);

  ProjectPage pullRequest(int number, PullRequestPart part, int page);

  ProjectPage searchPullRequests(String query, int page);

  ProjectPage runs(@Nullable String workflow, RunFilter filter, int page);

  ProjectPage jobs(long runId, int page);

  JobLog jobLog(Source job, long jobId);

  List<JobLog> failedJobLogs(long runId);
}
