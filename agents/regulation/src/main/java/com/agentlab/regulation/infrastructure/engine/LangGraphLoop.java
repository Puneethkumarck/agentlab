package com.agentlab.regulation.infrastructure.engine;

import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;
import static org.bsc.langgraph4j.action.AsyncNodeActionWithConfig.node_async;

import com.agentlab.platform.advisor.ModelReplies;
import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.domain.answer.AnswerRun;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

import org.bsc.langgraph4j.CompileConfig;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphDefinition;
import org.bsc.langgraph4j.GraphInput;
import org.bsc.langgraph4j.GraphRunnerException;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.StateGraph;
import org.springframework.ai.chat.client.AdvisorParams;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.model.tool.ToolCallingManager;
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
  private final CompiledGraph<LoopState> graph;

  LangGraphLoop(LoopRequests requests, ToolCallingManager toolCalling, AnswerProperties properties)
      throws GraphStateException {
    this.requests = requests;
    this.toolCalling = toolCalling;
    this.graph =
        new StateGraph<>(LoopState.serializer())
            .addNode(ASK, node_async((state, config) -> ask(state, runOf(config))))
            .addNode(LOOK_UP, node_async((state, config) -> lookUp(state, runOf(config))))
            .addEdge(GraphDefinition.START, ASK)
            .addConditionalEdges(
                ASK,
                edge_async(
                    state -> state.askedLookups().isPresent() ? LOOK_UP : GraphDefinition.END),
                Map.of(LOOK_UP, LOOK_UP, GraphDefinition.END, GraphDefinition.END))
            .addConditionalEdges(
                LOOK_UP,
                edge_async(state -> state.isOver() ? GraphDefinition.END : ASK),
                Map.of(ASK, ASK, GraphDefinition.END, GraphDefinition.END))
            .compile(
                CompileConfig.builder()
                    .recursionLimit(aboveTheBudget(properties.run().maxSteps()))
                    .build());
  }

  AnswerRun answer(AnswerRunContext run) {
    var config =
        RunnableConfig.builder().putMetadata(RUN, run).emitterExecutor(Runnable::run).build();
    try {
      graph.invoke(GraphInput.args(LoopState.startingWith(requests.firstMessages(run))), config);
    } catch (CompletionException wrapped) {
      throw causeOf(wrapped);
    }
    return run.outcome();
  }

  private Map<String, Object> ask(LoopState state, AnswerRunContext run) {
    var reply =
        requests
            .toAsk(run, state.messages())
            .advisors(AdvisorParams.toolCallingAdvisorAutoRegister(false))
            .call()
            .chatResponse();
    var messages = new ArrayList<>(state.messages());
    ModelReplies.output(reply).ifPresent(messages::add);
    return Map.of(LoopState.MESSAGES, messages);
  }

  private Map<String, Object> lookUp(LoopState state, AnswerRunContext run) {
    var asked = state.askedLookups().orElseThrow();
    var before = List.<Message>copyOf(state.messages().subList(0, state.messages().size() - 1));
    try {
      var result =
          toolCalling.executeToolCalls(
              requests.toLookUp(run, before), new ChatResponse(List.of(new Generation(asked))));
      return Map.of(
          LoopState.MESSAGES,
          new ArrayList<>(result.conversationHistory()),
          LoopState.OVER,
          result.returnDirect());
    } catch (ToolCallLimitExceededException exception) {
      log.info(
          "run {} ended after too many calls of one tool, limit {}",
          run.id(),
          exception.getLimit());
      return Map.of(LoopState.OVER, true);
    }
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
        || failure instanceof GraphRunnerException;
  }
}
