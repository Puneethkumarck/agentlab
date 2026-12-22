package com.agentlab.regulation.infrastructure.db.run;

import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.HELD_UNTIL;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.RUNS;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.endOf;
import static com.agentlab.regulation.infrastructure.db.run.SavedRunTable.isHeldBy;

import com.agentlab.regulation.domain.answer.RunHold;
import com.agentlab.regulation.domain.exceptions.RunStillGoingException;

import java.sql.Connection;
import java.util.LinkedList;
import javax.sql.DataSource;

import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.checkpoint.Checkpoint;
import org.bsc.langgraph4j.checkpoint.PostgresSaverV2;
import org.bsc.langgraph4j.serializer.StateSerializer;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;

public final class HeldRunSaver extends PostgresSaverV2 {

  public static final String HOLD = "regulation-hold";

  private HeldRunSaver(Builder builder) throws Exception {
    super(builder);
  }

  public static HeldRunSaver on(DataSource database, StateSerializer<?> serializer)
      throws Exception {
    var builder = new Builder();
    builder.datasource(database).stateSerializer(serializer).createTables(false);
    return new HeldRunSaver(builder);
  }

  @Override
  protected void insertCheckpoint(
      Connection transaction,
      RunnableConfig config,
      LinkedList<Checkpoint> earlier,
      Checkpoint step)
      throws Exception {
    renew(transaction, (RunHold) config.metadata(HOLD).orElseThrow());
    super.insertCheckpoint(transaction, config, earlier, step);
  }

  private static void renew(Connection transaction, RunHold hold) {
    var renewed =
        DSL.using(transaction, SQLDialect.POSTGRES)
            .update(RUNS)
            .set(HELD_UNTIL, endOf(hold.lease()))
            .where(isHeldBy(hold))
            .execute();
    if (renewed == 0) {
      throw RunStillGoingException.of();
    }
  }
}
