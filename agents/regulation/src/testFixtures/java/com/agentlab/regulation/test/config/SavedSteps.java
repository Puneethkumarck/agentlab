package com.agentlab.regulation.test.config;

import com.agentlab.regulation.domain.answer.RunHold;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.infrastructure.db.run.HeldRunSaver;

import java.util.Map;
import javax.sql.DataSource;

import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.checkpoint.Checkpoint;
import org.bsc.langgraph4j.serializer.std.ObjectStreamStateSerializer;
import org.bsc.langgraph4j.state.AgentState;
import org.jooq.DSLContext;

public record SavedSteps(DataSource dataSource, DSLContext database) {

  public void save(RunHold hold) throws Exception {
    var step =
        Checkpoint.builder().nodeId("ask").nextNodeId("look-up").state(Map.of("a", "b")).build();
    HeldRunSaver.on(dataSource, new ObjectStreamStateSerializer<>(AgentState::new))
        .put(
            RunnableConfig.builder()
                .threadId(hold.id().value())
                .putMetadata(HeldRunSaver.HOLD, hold)
                .build(),
            step);
  }

  public int count() {
    return database.fetchCount(database.selectFrom("regulation.lg4jcheckpoint"));
  }

  public int rowsOfTheLibrary() {
    return database
        .resultQuery(
            """
            SELECT (SELECT count(*) FROM regulation.lg4jthread)
                 + (SELECT count(*) FROM regulation.lg4jthreadtag)
                 + (SELECT count(*) FROM regulation.lg4jcheckpoint)
            """)
        .fetchSingleInto(Integer.class);
  }

  public void makeOld(SavedRunId id, int days) {
    database.execute(
        "UPDATE regulation.saved_run SET begun_at = now() - ? * interval '1 day' WHERE id = ?",
        days,
        id.value());
  }

  public int secondsHeld(SavedRunId id) {
    return database
        .resultQuery(
            """
            SELECT extract(epoch FROM held_until - now())::int FROM regulation.saved_run WHERE id = ?
            """,
            id.value())
        .fetchSingleInto(Integer.class);
  }
}
