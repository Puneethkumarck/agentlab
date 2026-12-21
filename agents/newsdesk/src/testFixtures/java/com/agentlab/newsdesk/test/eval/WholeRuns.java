package com.agentlab.newsdesk.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.NewsDay;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class WholeRuns {

  public static DigestRun digest(DigestEngine engine, NewsDay day, Variant variant) {
    return engine.digest(day, variant, true).run();
  }
}
