package com.agentlab.newsdesk.domain.digest;

import com.agentlab.newsdesk.domain.newsday.FeedGap;

import java.util.List;

public record DigestResult(DigestRun run, List<FeedGap> gaps) {

  public DigestResult {
    gaps = List.copyOf(gaps);
  }
}
