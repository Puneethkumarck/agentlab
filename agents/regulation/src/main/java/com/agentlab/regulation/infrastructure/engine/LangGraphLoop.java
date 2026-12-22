package com.agentlab.regulation.infrastructure.engine;

import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;
import static org.bsc.langgraph4j.action.AsyncNodeActionWithConfig.node_async;

import com.agentlab.platform.advisor.ModelReplies;
import com.agentlab.platform.answer.FinalAnswerCallback;
import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.run.RunId;
import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Branch;
import com.agentlab.regulation.domain.answer.RunHold;
import com.agentlab.regulation.domain.answer.SavedRun;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.answer.SavedRunRepository;
import com.agentlab.regulation.domain.exceptions.BranchRefusedException;
import com.agentlab.regulation.infrastructure.db.run.HeldRunSaver;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import javax.sql.DataSource;

import org.bsc.langgraph4j.CompileConfig;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphDefinition;
import org.bsc.langgraph4j.GraphInput;
import org.bsc.langgraph4j.GraphInterruptException;
import org.bsc.langgraph4j.GraphRunnerException;
import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.checkpoint.Checkpoint;
import org.bsc.langgraph4j.serializer.StateSerializer;
import org.bsc.langgraph4j.state.StateSnapshot;
import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
class LangGraphLoop {

  private static final String ASK = "ask";
  private static final String LOOK_UP = "look-up";
  private static final String RUN = "regulation-run";
  private static final int NODES_PER_STEP = 2;
  private static final int STEPS_TO_SPARE = 5;

  private final LoopRequests requests;
  private final ToolCallingManager toolCalling;
  private final Guardrails guardrails;
  private final SavedRunRepository savedRuns;
  private final StateSerializer<LoopState> serializer;
  private final HeldRunSaver saver;
  private final int longestResult;
  private final CompiledGraph<LoopState> graph;

  LangGraphLoop(
      LoopRequests requests,
      ToolCallingManager toolCalling,
      Guardrails guardrails,
      SavedRunRepository savedRuns,
      DataSource database,
      AnswerProperties properties)
      throws Exception {
    this.requests = requests;
    this.toolCalling = toolCalling;
    this.guardrails = guardrails;
    this.savedRuns = savedRuns;
    this.longestResult = properties.tools().resultMaxChars();
    this.serializer = LoopState.serializer();
    this.saver = HeldRunSaver.on(database, serializer);
    this.graph =
        new StateGraph<>(serializer)
            .addNode(ASK, node_async(this::ask))
            .addNode(LOOK_UP, node_async(this::lookUp))
            .addEdge(GraphDefinition.START, ASK)
            .addConditionalEdges(
                ASK,
                edge_async(LangGraphLoop::afterAsking),
                Map.of(ASK, ASK, LOOK_UP, LOOK_UP, GraphDefinition.END, GraphDefinition.END))
            .addConditionalEdges(
                LOOK_UP,
                edge_async(state -> state.outcome().isPresent() ? GraphDefinition.END : ASK),
                Map.of(ASK, ASK, GraphDefinition.END, GraphDefinition.END))
            .compile(
                CompileConfig.builder()
                    .checkpointSaver(saver)
                    .releaseThread(false)
                    .recursionLimit(aboveTheBudget(properties.run().maxSteps()))
                    .build());
  }

  Optional<RunProgress> progressOf(SavedRunId id) {
    return graph.stateOf(on(id).build()).map(StateSnapshot::state).map(LoopState::progress);
  }

  AnswerRun answer(AnswerRunContext run, SavedRun saved, RunHold hold) {
    if (!guardrails.checkInput(run.platform(), run.question().text())) {
      return run.outcome();
    }
    savedRuns.begin(saved, hold);
    return answer(
        run, hold, GraphInput.args(LoopState.goingOn(requests.firstMessages(run), run.progress())));
  }

  AnswerRun goOn(AnswerRunContext run, RunHold hold) {
    log.info("run {} goes on after {}", run.id(), run.platform().usage());
    return answer(run, hold, GraphInput.resume());
  }

  Checkpoint startOf(Branch branch, RunId id) {
    var steps = List.copyOf(saver.list(on(branch.from().run()).build())).reversed();
    var number = branch.from().step();
    if (number >= steps.size()) {
      throw BranchRefusedException.noStep(branch.from(), steps.size());
    }
    var step = steps.get(number);
    if (stateOf(step).outcome().isPresent()) {
      throw BranchRefusedException.ended(branch.from());
    }
    var change = branch.change();
    if (change == null) {
      return startAt(
          step, stateOf(step).progress().as(id), stateOf(step).changedResult().orElse(null));
    }
    if (!step.getNodeId().equals(LOOK_UP) || number == 0) {
      throw BranchRefusedException.noLookup(branch.from());
    }
    var asking = steps.get(number - 1);
    var lookups =
        stateOf(asking).askedLookups().stream()
            .flatMap(asked -> asked.getToolCalls().stream())
            .filter(call -> !call.name().equals(FinalAnswerCallback.NAME))
            .toList();
    if (lookups.isEmpty()) {
      throw BranchRefusedException.noLookup(branch.from());
    }
    var wanted = Objects.requireNonNullElse(change.lookup(), lookups.size() == 1 ? 1 : 0);
    if (wanted < 1 || wanted > lookups.size()) {
      throw BranchRefusedException.chooseALookup(
          branch.from(), lookups.stream().map(AssistantMessage.ToolCall::name).toList());
    }
    var text = Fence.unwrap(change.result());
    if (text.length() > longestResult) {
      throw BranchRefusedException.tooLong(text.length(), longestResult);
    }
    return startAt(
        asking,
        stateOf(asking).progress().as(id).forgettingTheLastStep(),
        new ChangedResult(lookups.get(wanted - 1).id(), text));
  }

  void save(Checkpoint start, RunHold hold) {
    try {
      saver.put(on(hold.id()).putMetadata(HeldRunSaver.HOLD, hold).build(), start);
    } catch (RuntimeException failure) {
      throw failure;
    } catch (Exception failure) {
      throw new IllegalStateException("The first step of the branch could not be saved", failure);
    }
  }

  private static Checkpoint startAt(
      Checkpoint step, RunProgress progress, @Nullable ChangedResult changed) {
    return Checkpoint.builder()
        .nodeId(step.getNodeId())
        .nextNodeId(step.getNextNodeId())
        .state(LoopState.branched(step.getState(), progress, changed))
        .build();
  }

  private LoopState stateOf(Checkpoint step) {
    return serializer.stateOf(step.getState());
  }

  private AnswerRun answer(AnswerRunContext run, RunHold hold, GraphInput input) {
    var config =
        on(hold.id())
            .putMetadata(RUN, run)
            .putMetadata(HeldRunSaver.HOLD, hold)
            .emitterExecutor(Runnable::run)
            .build();
    try {
      graph.invoke(input, config);
    } catch (CompletionException wrapped) {
      throw causeOf(wrapped);
    }
    var ended = graph.stateOf(config).map(StateSnapshot::state).flatMap(LoopState::outcome);
    ended.ifPresent(outcome -> savedRuns.end(hold, outcome));
    return ended.orElseGet(run::outcome);
  }

  private Map<String, Object> ask(LoopState state, RunnableConfig config)
      throws GraphInterruptException {
    var run = runOf(config);
    if (run.isOutOfTime()) {
      throw pause(config);
    }
    var before = run.progress();
    var received = new ReceivedReply(state.lateReply());
    var reply = requests.toAskOnce(run, state.messages(), received).call().chatResponse();
    if (run.isOutOfTime()) {
      var late = received.toKeep().orElseThrow(() -> pause(config));
      return LoopState.outOfTime(state.messages(), run.progress().beforeTheCallOf(before), late);
    }
    return requests
        .remind(run, state.messages(), reply)
        .map(reminded -> LoopState.goingOn(reminded, run.progress()))
        .orElseGet(() -> afterReply(state, run, reply));
  }

  private static Map<String, Object> afterReply(
      LoopState state, AnswerRunContext run, @Nullable ChatResponse reply) {
    var messages = new ArrayList<>(state.messages());
    var output = ModelReplies.output(reply);
    output.ifPresent(messages::add);
    return output.filter(AssistantMessage::hasToolCalls).isPresent()
        ? LoopState.goingOn(messages, run.progress())
        : LoopState.ended(messages, run.progress(), run.outcome());
  }

  private static String afterAsking(LoopState state) {
    if (state.outcome().isPresent()) {
      return GraphDefinition.END;
    }
    return state.askedLookups().isPresent() ? LOOK_UP : ASK;
  }

  private Map<String, Object> lookUp(LoopState state, RunnableConfig config) {
    var run = runOf(config);
    var asked = state.askedLookups().orElseThrow();
    var before = List.<Message>copyOf(state.messages().subList(0, state.messages().size() - 1));
    try {
      var result =
          state
              .changedResult()
              .filter(changed -> changed.isFor(asked))
              .map(changed -> lookUpTheOthers(run, before, asked, changed))
              .orElseGet(() -> lookUp(run, before, asked));
      var messages = result.conversationHistory();
      return result.returnDirect()
          ? LoopState.ended(messages, run.progress(), run.outcome())
          : LoopState.goingOn(messages, run.progress());
    } catch (ToolCallLimitExceededException exception) {
      log.info(
          "run {} ended after too many calls of one tool, limit {}",
          run.id(),
          exception.getLimit());
      return LoopState.ended(state.messages(), run.progress(), run.outcome());
    }
  }

  private ToolExecutionResult lookUp(
      AnswerRunContext run, List<Message> before, AssistantMessage asked) {
    return toolCalling.executeToolCalls(
        requests.toLookUp(run, before), new ChatResponse(List.of(new Generation(asked))));
  }

  private ToolExecutionResult lookUpTheOthers(
      AnswerRunContext run, List<Message> before, AssistantMessage asked, ChangedResult changed) {
    var others = changed.otherLookups(asked);
    if (!others.hasToolCalls()) {
      return ToolExecutionResult.builder()
          .conversationHistory(changed.history(before, asked, List.of()))
          .build();
    }
    var result = lookUp(run, before, others);
    var given = (ToolResponseMessage) result.conversationHistory().getLast();
    return ToolExecutionResult.builder()
        .conversationHistory(changed.history(before, asked, given.getResponses()))
        .returnDirect(result.returnDirect())
        .build();
  }

  private static GraphInterruptException pause(RunnableConfig config) {
    return new GraphInterruptException(config, "The time of the run is up");
  }

  private static RunnableConfig.Builder on(SavedRunId id) {
    return RunnableConfig.builder().threadId(id.value());
  }

  private static AnswerRunContext runOf(RunnableConfig config) {
    return (AnswerRunContext) config.metadata(RUN).orElseThrow();
  }

  private static int aboveTheBudget(int maxSteps) {
    return NODES_PER_STEP * (maxSteps + STEPS_TO_SPARE);
  }

  private static RuntimeException causeOf(CompletionException wrapped) {
    Throwable failure = wrapped;
    while (isALayerOfTheLibrary(failure) && failure.getCause() != null) {
      failure = failure.getCause();
    }
    if (failure instanceof Error error) {
      throw error;
    }
    return failure instanceof RuntimeException exception
        ? exception
        : new IllegalStateException("The graph of the run failed", failure);
  }

  private static boolean isALayerOfTheLibrary(Throwable failure) {
    return failure instanceof CompletionException
        || failure instanceof ExecutionException
        || failure instanceof GraphRunnerException
        || failure.getClass() == RuntimeException.class;
  }
}
