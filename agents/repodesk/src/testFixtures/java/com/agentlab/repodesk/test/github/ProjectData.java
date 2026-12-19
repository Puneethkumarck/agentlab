package com.agentlab.repodesk.test.github;

import java.util.List;
import java.util.Map;

public record ProjectData(
    List<Map<String, Object>> issues,
    List<Map<String, Object>> pullRequests,
    Map<String, List<Map<String, Object>>> comments,
    Map<String, List<Map<String, Object>>> changedFiles,
    Map<String, List<Map<String, Object>>> reviews,
    List<Map<String, Object>> runs,
    Map<String, List<Map<String, Object>>> jobs,
    Map<String, String> logs) {

  public ProjectData withIssues(List<Map<String, Object>> others) {
    return new ProjectData(others, pullRequests, comments, changedFiles, reviews, runs, jobs, logs);
  }
}
