package com.agentlab.platform.checkpoint;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.SavedStage;
import com.agentlab.platform.test.postgres.SharedPostgres;

import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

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

  public static DSLContext checkpointDatabase() {
    var database = SharedPostgres.newDatabase();
    var source =
        new DriverManagerDataSource(database.url(), database.username(), database.password());
    CheckpointTables.createdIn(source);
    return DSL.using(source, SQLDialect.POSTGRES);
  }

  public static long claimsThatWon(CheckpointStore store, int atOnce) {
    var claims =
        IntStream.range(0, atOnce)
            .mapToObj(_ ->
                CompletableFuture.supplyAsync(() -> store.claim(claimBy(RunId.random())))
                    .handle((hold, refused) -> refused == null))
            .toList();
    return claims.stream().filter(CompletableFuture::join).count();
  }
}
