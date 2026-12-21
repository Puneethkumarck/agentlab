package com.agentlab.platform.checkpoint;

import static com.agentlab.platform.checkpoint.CheckpointFixtures.GROUP;
import static com.agentlab.platform.checkpoint.CheckpointFixtures.KEY;
import static com.agentlab.platform.checkpoint.CheckpointFixtures.MARGIN;
import static com.agentlab.platform.checkpoint.CheckpointFixtures.ONE_STEP;
import static com.agentlab.platform.checkpoint.CheckpointFixtures.PINNED;
import static com.agentlab.platform.checkpoint.CheckpointFixtures.SELECT;
import static com.agentlab.platform.checkpoint.CheckpointFixtures.TIMEOUT;
import static com.agentlab.platform.checkpoint.CheckpointFixtures.TWO_STEPS;
import static com.agentlab.platform.checkpoint.CheckpointFixtures.claimBy;
import static com.agentlab.platform.checkpoint.CheckpointFixtures.freshClaimBy;
import static com.agentlab.platform.checkpoint.CheckpointFixtures.servedByFallback;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.test.postgres.SharedPostgres;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.sql.DataSource;

import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class PostgresCheckpointStoreIntegrationTest {

  private static final DSLContext SQL = DSL.using(database(), SQLDialect.POSTGRES);
  private static final RunId FIRST = RunId.random();
  private static final RunId SECOND = RunId.random();
  private static final Duration LEASE = TIMEOUT.plus(MARGIN);

  private final MovableClock clock = new MovableClock();
  private final CheckpointStore store = new PostgresCheckpointStore(SQL, clock, MARGIN);

  private static DataSource database() {
    var database = SharedPostgres.newDatabase();
    var source =
        new DriverManagerDataSource(database.url(), database.username(), database.password());
    CheckpointTables.createdIn(source);
    return source;
  }

  static Stream<RunClaim> claimsOfAHeldKey() {
    return Stream.of(claimBy(SECOND), freshClaimBy(SECOND));
  }

  @BeforeEach
  void startEmpty() {
    SQL.execute("DELETE FROM agentlab_checkpoints.run_claim");
  }

  @ParameterizedTest
  @MethodSource("claimsOfAHeldKey")
  void shouldRefuseAKeyThatARunHoldsAndKeepItsCheckpoints(RunClaim second) {
    // given
    store.claim(claimBy(FIRST)).save(SELECT, ONE_STEP);

    // when / then
    assertThatThrownBy(() -> store.claim(second)).isInstanceOf(KeyHeldException.class);
    clock.advance(LEASE);
    assertThat(store.claim(claimBy(SECOND)).earlierRun()).contains(new EarlierRun(FIRST, ONE_STEP));
  }

  @Test
  void shouldGiveACrashedRunsCheckpointsOnceItsLeaseIsOver() {
    // given
    var crashed = store.claim(claimBy(FIRST));
    crashed.save(SELECT, ONE_STEP);
    crashed.save(GROUP, TWO_STEPS);
    clock.advance(LEASE);

    // when
    var resumed = store.claim(claimBy(SECOND));

    // then
    assertThat(resumed.earlierRun()).contains(new EarlierRun(FIRST, TWO_STEPS));
    assertThat(resumed.find("select", "items=1,2")).contains(SELECT.output());
    assertThat(resumed.find("group", "items=1")).contains(GROUP.output());
    assertThat(resumed.find("select", "items=1")).isEmpty();
  }

  @Test
  void shouldRenewTheLeaseWithEachCheckpoint() {
    // given
    var first = store.claim(claimBy(FIRST));
    clock.advance(LEASE.minusSeconds(1));
    first.save(SELECT, ONE_STEP);
    clock.advance(LEASE.minusSeconds(1));

    // when / then
    assertThatThrownBy(() -> store.claim(claimBy(SECOND))).isInstanceOf(KeyHeldException.class);
  }

  @Test
  void shouldResumeAtOnceFromAReleasedRunWithItsLastUsage() {
    // given
    var first = store.claim(claimBy(FIRST));
    first.save(SELECT, ONE_STEP);
    first.release(TWO_STEPS);

    // when
    var resumed = store.claim(claimBy(SECOND));

    // then
    assertThat(resumed.earlierRun()).contains(new EarlierRun(FIRST, TWO_STEPS));
  }

  @Test
  void shouldStartAnewWhenTheReleasedRunFinishedNoStage() {
    // given
    store.claim(claimBy(FIRST)).release(ONE_STEP);

    // when
    var second = store.claim(claimBy(SECOND));

    // then
    assertThat(second.earlierRun()).isEmpty();
  }

  @Test
  void shouldLeaveNothingOfADiscardedRun() {
    // given
    var first = store.claim(claimBy(FIRST));
    first.save(SELECT, ONE_STEP);
    first.discard();

    // when
    var second = store.claim(claimBy(SECOND));

    // then
    assertThat(second.earlierRun()).isEmpty();
    assertThat(second.find("select", "items=1,2")).isEmpty();
  }

  @Test
  void shouldDeleteTheOlderCheckpointsForAFreshRun() {
    // given
    var first = store.claim(claimBy(FIRST));
    first.save(SELECT, ONE_STEP);
    first.release(ONE_STEP);

    // when
    var fresh = store.claim(freshClaimBy(SECOND));

    // then
    assertThat(fresh.earlierRun()).isEmpty();
    fresh.release(PaidUsage.NONE);
    assertThat(store.claim(claimBy(FIRST)).earlierRun()).isEmpty();
  }

  @Test
  void shouldResumeOnlyFromStagesOfThePinnedModel() {
    // given
    var first = store.claim(claimBy(FIRST));
    first.save(SELECT, ONE_STEP);
    first.save(servedByFallback(GROUP), TWO_STEPS);
    first.release(TWO_STEPS);

    // when
    var resumed = store.claim(claimBy(SECOND));

    // then
    assertThat(resumed.find("select", "items=1,2")).contains(SELECT.output());
    assertThat(resumed.find("group", "items=1")).isEmpty();
  }

  @Test
  void shouldChangeNothingForARunThatLostItsKey() {
    // given
    var lost = store.claim(claimBy(FIRST));
    clock.advance(LEASE);
    var holder = store.claim(claimBy(SECOND));
    holder.save(SELECT, ONE_STEP);

    // when
    lost.save(GROUP, TWO_STEPS);
    lost.release(TWO_STEPS);
    lost.discard();

    // then
    assertThatThrownBy(() -> store.claim(claimBy(FIRST))).isInstanceOf(KeyHeldException.class);
    clock.advance(LEASE);
    var next = store.claim(claimBy(RunId.random()));
    assertThat(next.earlierRun()).contains(new EarlierRun(SECOND, ONE_STEP));
    assertThat(next.find("group", "items=1")).isEmpty();
  }

  @Test
  void shouldKeepOtherKeysApart() {
    // given
    store.claim(claimBy(FIRST)).save(SELECT, ONE_STEP);
    var otherPrompts = new CheckpointKey(KEY.agent(), KEY.request(), "select@v2");

    // when
    var other = store.claim(new RunClaim(otherPrompts, SECOND, PINNED, TIMEOUT, false));

    // then
    assertThat(other.earlierRun()).isEmpty();
  }

  @Test
  void shouldGiveAFreeOrExpiredKeyToExactlyOneOfManyClaims() {
    // when
    var free = claimsThatWon();
    clock.advance(LEASE);
    var expired = claimsThatWon();

    // then
    assertThat(List.of(free, expired)).containsExactly(1L, 1L);
  }

  private long claimsThatWon() {
    var claims =
        IntStream.range(0, 16)
            .mapToObj(_ ->
                CompletableFuture.supplyAsync(() -> store.claim(claimBy(RunId.random())))
                    .handle((hold, refused) -> refused == null))
            .toList();
    return claims.stream().filter(CompletableFuture::join).count();
  }
}
