package com.agentlab.platform.checkpoint;

import static org.jooq.impl.DSL.excluded;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.SavedStage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.jooq.exception.DataAccessException;
import org.jooq.impl.DSL;
import org.jspecify.annotations.Nullable;
import org.springframework.core.NestedRuntimeException;

@Slf4j
@RequiredArgsConstructor
public final class PostgresCheckpointStore implements CheckpointStore {

  private static final Table<Record> CLAIM = table(name(CheckpointTables.SCHEMA, "run_claim"));
  private static final Table<Record> STAGE =
      table(name(CheckpointTables.SCHEMA, "stage_checkpoint"));
  private static final Field<String> AGENT = field(name("agent"), String.class);
  private static final Field<String> REQUEST = field(name("request"), String.class);
  private static final Field<String> VERSIONS = field(name("versions"), String.class);
  private static final Field<UUID> RUN = field(name("run_id"), UUID.class);
  private static final Field<OffsetDateTime> LEASE =
      field(name("lease_until"), OffsetDateTime.class);
  private static final Field<Integer> STEPS = field(name("steps"), Integer.class);
  private static final Field<Long> TOKENS = field(name("tokens"), Long.class);
  private static final Field<String> STAGE_NAME = field(name("stage"), String.class);
  private static final Field<String> INPUT = field(name("input"), String.class);
  private static final Field<String> MODEL = field(name("model"), String.class);
  private static final Field<String> OUTPUT = field(name("output"), String.class);

  private final DSLContext database;
  private final Clock clock;
  private final Duration leaseMargin;
  private final Map<UUID, Ending> unwrittenEndings = new ConcurrentHashMap<>();

  @Override
  public RunHold claim(RunClaim claim) {
    return database.transactionResult(configuration -> claim(configuration.dsl(), claim));
  }

  private RunHold claim(DSLContext sql, RunClaim claim) {
    var key = claim.key();
    var lease = claim.timeout().plus(leaseMargin);
    var isNew =
        sql.insertInto(CLAIM)
                .set(AGENT, key.agent())
                .set(REQUEST, key.request())
                .set(VERSIONS, key.versions())
                .set(RUN, claim.runId().value())
                .set(LEASE, now().plus(lease))
                .set(STEPS, 0)
                .set(TOKENS, 0L)
                .onConflictDoNothing()
                .execute()
            == 1;
    if (isNew) {
      return new Hold(claim, lease, null, Map.of());
    }
    var held = sql.selectFrom(CLAIM).where(is(key)).forUpdate().fetchOne();
    if (held == null) {
      return claim(sql, claim);
    }
    var ending = unwrittenEndings.get(held.get(RUN));
    if (ending == null && held.get(LEASE).isAfter(now())) {
      throw KeyHeldException.of(key);
    }
    var startsAnew = claim.fresh() || (ending != null && !ending.isResumable());
    var outputs = startsAnew ? Map.<StageKey, String>of() : outputs(sql, claim);
    var resumes = !outputs.isEmpty();
    var usage = resumes ? usageOf(held, ending) : PaidUsage.NONE;
    if (!resumes) {
      sql.deleteFrom(STAGE).where(is(key)).execute();
    }
    sql.update(CLAIM)
        .set(RUN, claim.runId().value())
        .set(LEASE, now().plus(lease))
        .set(STEPS, usage.steps())
        .set(TOKENS, usage.tokens())
        .where(is(key))
        .execute();
    var earlier = resumes ? new EarlierRun(new RunId(held.get(RUN)), usage, outputs.size()) : null;
    return new Hold(claim, lease, earlier, outputs);
  }

  private static Map<StageKey, String> outputs(DSLContext sql, RunClaim claim) {
    return sql.select(STAGE_NAME, INPUT, OUTPUT)
        .from(STAGE)
        .where(is(claim.key()).and(MODEL.eq(claim.pinnedModel())))
        .fetchMap(row -> new StageKey(row.value1(), row.value2()), row -> row.value3());
  }

  private static PaidUsage usageOf(Record held, @Nullable Ending ending) {
    var last = ending == null ? PaidUsage.NONE : ending.usage();
    return new PaidUsage(
        Math.max(held.get(STEPS), last.steps()), Math.max(held.get(TOKENS), last.tokens()));
  }

  private OffsetDateTime now() {
    return OffsetDateTime.now(clock);
  }

  private static Condition is(CheckpointKey key) {
    return AGENT.eq(key.agent()).and(REQUEST.eq(key.request())).and(VERSIONS.eq(key.versions()));
  }

  private record StageKey(String stage, String input) {}

  private record Ending(boolean isResumable, PaidUsage usage) {}

  private final class Hold implements RunHold {

    private final RunClaim claim;
    private final Duration lease;
    private final @Nullable EarlierRun earlierRun;
    private final Map<StageKey, String> outputs;

    private Hold(
        RunClaim claim,
        Duration lease,
        @Nullable EarlierRun earlierRun,
        Map<StageKey, String> outputs) {
      this.claim = claim;
      this.lease = lease;
      this.earlierRun = earlierRun;
      this.outputs = new ConcurrentHashMap<>(outputs);
    }

    @Override
    public Optional<EarlierRun> earlierRun() {
      return Optional.ofNullable(earlierRun);
    }

    @Override
    public Optional<String> find(String stage, String input) {
      return Optional.ofNullable(outputs.get(new StageKey(stage, input)));
    }

    @Override
    public void save(SavedStage stage, PaidUsage usage) {
      write(
          "save stage " + stage.stage(),
          sql -> {
            var held = renew(sql, usage, now().plus(lease));
            if (held) {
              insert(sql, stage);
            }
            return held;
          });
    }

    @Override
    public void release(PaidUsage usage) {
      end("release its key", new Ending(true, usage), sql -> renew(sql, usage, now()));
    }

    @Override
    public void discard() {
      end(
          "delete its checkpoints",
          new Ending(false, PaidUsage.NONE),
          sql -> sql.deleteFrom(CLAIM).where(isHeld()).execute() == 1);
    }

    private boolean renew(DSLContext sql, PaidUsage usage, OffsetDateTime until) {
      return sql.update(CLAIM)
              .set(LEASE, until)
              .set(STEPS, DSL.greatest(STEPS, DSL.val(usage.steps())))
              .set(TOKENS, DSL.greatest(TOKENS, DSL.val(usage.tokens())))
              .where(isHeld())
              .execute()
          == 1;
    }

    private void insert(DSLContext sql, SavedStage stage) {
      var key = claim.key();
      sql.insertInto(STAGE)
          .set(AGENT, key.agent())
          .set(REQUEST, key.request())
          .set(VERSIONS, key.versions())
          .set(STAGE_NAME, stage.stage())
          .set(INPUT, stage.input())
          .set(MODEL, stage.model())
          .set(OUTPUT, stage.output())
          .onConflict(AGENT, REQUEST, VERSIONS, STAGE_NAME, INPUT)
          .doUpdate()
          .set(MODEL, excluded(MODEL))
          .set(OUTPUT, excluded(OUTPUT))
          .execute();
    }

    private Condition isHeld() {
      return is(claim.key()).and(RUN.eq(claim.runId().value()));
    }

    private void end(String what, Ending ending, Predicate<DSLContext> statement) {
      if (!write(what, statement)) {
        unwrittenEndings.put(claim.runId().value(), ending);
      }
    }

    private boolean write(String what, Predicate<DSLContext> statement) {
      try {
        if (!database.transactionResult(tx -> statement.test(tx.dsl()))) {
          log.warn("run {} lost its request key and could not {}", claim.runId(), what);
        }
        return true;
      } catch (DataAccessException | NestedRuntimeException failure) {
        log.warn("run {} could not {}", claim.runId(), what, failure);
        return false;
      }
    }
  }
}
