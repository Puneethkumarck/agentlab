package com.agentlab.newsdesk.domain.digest;

import com.agentlab.newsdesk.domain.newsday.FeedGap;
import com.agentlab.platform.run.RunId;

import java.time.Instant;
import java.util.List;

import org.jspecify.annotations.Nullable;

public record DigestResult(
    DigestRun run, @Nullable RunId resumedFrom, @Nullable Instant builtAt, List<FeedGap> gaps) {

  public DigestResult {
    gaps = List.copyOf(gaps);
  }
}
