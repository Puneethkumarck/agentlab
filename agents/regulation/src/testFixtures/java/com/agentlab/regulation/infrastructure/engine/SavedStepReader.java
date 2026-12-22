package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.regulation.infrastructure.db.run.HeldRunSaver;

import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.checkpoint.Checkpoint;
import org.bsc.langgraph4j.serializer.StateSerializer;
import org.springframework.ai.chat.messages.Message;

public final class SavedStepReader {

  private final StateSerializer<LoopState> serializer = LoopState.serializer();
  private final HeldRunSaver saver;

  public SavedStepReader(DataSource database) throws Exception {
    this.saver = HeldRunSaver.on(database, serializer);
  }

  public List<SavedStep> stepsOf(String id) {
    var saved = List.copyOf(saver.list(RunnableConfig.builder().threadId(id).build())).reversed();
    var steps = new ArrayList<SavedStep>();
    var messagesBefore = 0;
    var tokensBefore = 0L;
    var wasLate = false;
    for (var checkpoint : saved) {
      var state = serializer.stateOf(checkpoint.getState());
      var step = step(checkpoint, state, messagesBefore, tokensBefore, wasLate);
      steps.add(step);
      messagesBefore = state.messages().size();
      tokensBefore = step.tokensSoFar();
      wasLate = state.lateReply() != null;
    }
    return steps;
  }

  private static SavedStep.Reply replyOf(boolean isLate, boolean wasLate) {
    if (isLate) {
      return SavedStep.Reply.LATE;
    }
    return wasLate ? SavedStep.Reply.OF_THE_STEP_BEFORE : SavedStep.Reply.IN_TIME;
  }

  private static SavedStep step(
      Checkpoint checkpoint,
      LoopState state,
      int messagesBefore,
      long tokensBefore,
      boolean wasLate) {
    var messages = state.messages();
    var added =
        new ArrayList<Message>(
            messages.subList(Math.min(messagesBefore, messages.size()), messages.size()));
    var used = state.progress().used();
    var late = state.lateReply();
    if (late != null) {
      added.add(late.message());
    } else if (wasLate && !added.isEmpty()) {
      added.removeFirst();
    }
    return new SavedStep(
        checkpoint.getNodeId(),
        added,
        used.steps(),
        used.tokens(),
        late == null ? used.tokens() - tokensBefore : late.tokens(),
        replyOf(late != null, wasLate),
        state.changedResult().map(ChangedResult::callId).orElse(null));
  }
}
