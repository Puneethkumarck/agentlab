package com.agentlab.regulation.infrastructure.db.run;

import com.agentlab.regulation.domain.answer.RunHold;

import java.util.Map;
import javax.sql.DataSource;

import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.checkpoint.Checkpoint;
import org.bsc.langgraph4j.serializer.std.ObjectStreamStateSerializer;
import org.bsc.langgraph4j.state.AgentState;
import org.jooq.DSLContext;

record SavedSteps(DataSource dataSource, DSLContext database) {

  void save(RunHold hold) throws Exception {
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

  int count() {
    return database.fetchCount(database.selectFrom("regulation.lg4jcheckpoint"));
  }
}
