package com.agentlab.repodesk.test.github;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.Map;

@NoArgsConstructor(access = PRIVATE)
public final class LoggedJobs {

  private static final String EVAL_WORKFLOW = "eval";

  public static boolean holds(Map<String, Object> job) {
    return "failure".equals(job.get("conclusion"))
        || EVAL_WORKFLOW.equals(job.get("workflow_name"));
  }
}
