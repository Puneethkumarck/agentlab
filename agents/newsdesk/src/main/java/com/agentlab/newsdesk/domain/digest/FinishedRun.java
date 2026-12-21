package com.agentlab.newsdesk.domain.digest;

import com.agentlab.platform.run.RunId;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

public record FinishedRun(DigestRun run, @Nullable RunId resumedFrom, @Nullable Instant builtAt) {

  public FinishedRun(DigestRun run, @Nullable RunId resumedFrom) {
    this(run, resumedFrom, null);
  }

  public static FinishedRun of(StoredDigest stored) {
    return new FinishedRun(stored.run(), null, stored.builtAt());
  }
}
