package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.platform.checkpoint.EarlierRun;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;

public interface DigestWorkflow {

  Variant variant();

  RunBudget budget(NewsDay day);

  default RunBudget resumedBudget(NewsDay day, EarlierRun earlier) {
    return budget(day);
  }

  String promptVersions();

  DigestRun run(RunContext run, NewsDay day);
}
