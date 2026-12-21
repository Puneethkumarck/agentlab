package com.agentlab.platform.checkpoint;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.RunId;

import lombok.NoArgsConstructor;

import java.time.Duration;

@NoArgsConstructor(access = PRIVATE)
public final class CheckpointFixtures {

  public static final String PINNED = "primary";
  public static final String FALLBACK = "fallback";
  public static final Duration TIMEOUT = Duration.ofMinutes(6);
  public static final Duration MARGIN = Duration.ofMinutes(2);
  public static final CheckpointKey KEY = new CheckpointKey("newsdesk", "day-hash", "select@v1");
  public static final SavedStage SELECT =
      new SavedStage("select", "items=1,2", PINNED, "{\"items\":[1]}");
  public static final SavedStage GROUP =
      new SavedStage("group", "items=1", PINNED, "{\"stories\":[]}");
  public static final PaidUsage ONE_STEP = new PaidUsage(1, 100);
  public static final PaidUsage TWO_STEPS = new PaidUsage(2, 250);

  public static RunClaim claimBy(RunId run) {
    return new RunClaim(KEY, run, PINNED, TIMEOUT, false);
  }

  public static RunClaim freshClaimBy(RunId run) {
    return new RunClaim(KEY, run, PINNED, TIMEOUT, true);
  }

  public static SavedStage servedByFallback(SavedStage stage) {
    return new SavedStage(stage.stage(), stage.input(), FALLBACK, stage.output());
  }
}
