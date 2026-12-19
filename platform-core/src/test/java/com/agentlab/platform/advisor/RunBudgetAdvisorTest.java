package com.agentlab.platform.advisor;

import static com.agentlab.platform.advisor.ChatClientFixtures.ask;
import static com.agentlab.platform.advisor.ChatClientFixtures.client;
import static com.agentlab.platform.advisor.ChatClientFixtures.tool;
import static com.agentlab.platform.advisor.RunBudgetFixtures.askInParallel;
import static com.agentlab.platform.advisor.RunBudgetFixtures.withUsage;
import static com.agentlab.platform.run.RunFixtures.GOAL;
import static com.agentlab.platform.run.RunFixtures.run;
import static com.agentlab.platform.run.RunFixtures.workflow;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCalls;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.advisor.RunBudgetFixtures.HeldModel;
import com.agentlab.platform.advisor.RunBudgetFixtures.SlowModel;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.run.RunUsage;
import com.agentlab.platform.test.model.ScriptedChatModel;
import com.agentlab.platform.test.model.ScriptedChatModel.Turn;

import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.tool.ToolCallback;

class RunBudgetAdvisorTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final List<String> toolInputs = new CopyOnWriteArrayList<>();
  private final AtomicLong nanos = new AtomicLong();
  private final List<ToolCallback> tools =
      Stream.of("search", GOAL)
          .map(name ->
              tool(
                  name,
                  GOAL.equals(name),
                  input -> toolInputs.add(input.isEmpty() ? "{}" : JSON.writeValueAsString(input))))
          .toList();

  @Test
  void shouldRefuseModelCallBeyondStepCap() {
    // given
    var run = run(new RunBudget(2, 10_000, Duration.ofSeconds(10)), nanos);
    var model =
        ScriptedChatModel.replying(
            toolCall("c1", "search", "{\"q\":\"a\"}"),
            toolCall("c2", "search", "{\"q\":\"b\"}"),
            text("never sent"));

    // when
    var reply = ask(model, run, tools, Map.of(), new RunBudgetAdvisor());

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.STEP_LIMIT);
    assertThat(model.prompts()).hasSize(2);
    assertThat(toolInputs).containsExactly("{\"q\":\"a\"}", "{\"q\":\"b\"}");
    assertThat(reply.hasToolCalls()).isFalse();
  }

  @Test
  void shouldStopAfterReplyOverTokenBudgetWithoutRunningItsTools() {
    // given
    var run = run(new RunBudget(5, 1_000, Duration.ofSeconds(10)), nanos);
    var model =
        ScriptedChatModel.replying(withUsage(toolCall("c1", "search", "{\"q\":\"a\"}"), 900, 200));

    // when
    var reply = ask(model, run, tools, Map.of(), new RunBudgetAdvisor());

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.BUDGET_EXHAUSTED);
    assertThat(run.usage().tokens()).isEqualTo(1_100);
    assertThat(toolInputs).isEmpty();
    assertThat(reply.hasToolCalls()).isFalse();
  }

  @Test
  void shouldStopAfterReplyPastTimeout() {
    // given
    var run = run(new RunBudget(5, 1_000, Duration.ofSeconds(1)), nanos);
    var model = new SlowModel(nanos, toolCall("c1", "search", "{\"q\":\"a\"}"));

    // when
    ask(model, run, tools, Map.of(), new RunBudgetAdvisor());

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.TIMEOUT);
    assertThat(toolInputs).isEmpty();
  }

  @Test
  void shouldStagnateOnSameCallsWithReorderedJsonArguments() {
    // given
    var run = run(new RunBudget(5, 10_000, Duration.ofSeconds(10)), nanos);
    var model =
        ScriptedChatModel.replying(
            toolCalls(
                new ToolCall("c1", "function", "search", "{\"q\":\"a\",\"n\":1}"),
                new ToolCall("c2", "function", "search", "{}")),
            toolCalls(
                new ToolCall("c3", "function", "search", "{}"),
                new ToolCall("c4", "function", "search", "{ \"n\": 1, \"q\": \"a\" }")));

    // when
    ask(model, run, tools, Map.of(), new RunBudgetAdvisor());

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.STAGNATED);
    assertThat(model.prompts()).hasSize(2);
    assertThat(toolInputs).containsExactly("{\"q\":\"a\",\"n\":1}", "{}");
  }

  @Test
  void shouldCountParallelToolCallsAsOneStep() {
    // given
    var run = run(new RunBudget(5, 10_000, Duration.ofSeconds(10)), nanos);
    var model =
        ScriptedChatModel.replying(
            toolCalls(
                new ToolCall("c1", "function", "search", "{\"q\":\"a\"}"),
                new ToolCall("c2", "function", "search", "{\"q\":\"b\"}")),
            text("done"));
    ask(model, run, tools, Map.of(), new RunBudgetAdvisor());

    // when
    var usage = run.usage();

    // then
    assertThat(usage.steps()).isEqualTo(2);
  }

  @Test
  void shouldLetGoalToolEndRunOnItsLastStep() {
    // given
    var run = run(new RunBudget(2, 10_000, Duration.ofSeconds(10)), nanos);
    var model =
        ScriptedChatModel.replying(
            toolCall("c1", "search", "{\"q\":\"a\"}"), toolCall("c2", GOAL, "{\"answer\":\"x\"}"));

    // when
    ask(model, run, tools, Map.of(), new RunBudgetAdvisor());

    // then
    assertThat(run.stopOutcome()).isEmpty();
    assertThat(toolInputs).containsExactly("{\"q\":\"a\"}", "{\"answer\":\"x\"}");
  }

  @Test
  void shouldCountReplyWithoutUsageAsZeroTokens() {
    // given
    var run = run(new RunBudget(5, 10, Duration.ofSeconds(10)), nanos);
    var model = ScriptedChatModel.replying(text("done"));

    // when
    var reply = ask(model, run, tools, Map.of(), new RunBudgetAdvisor());

    // then
    assertThat(run.stopOutcome()).isEmpty();
    assertThat(run.usage().tokens()).isZero();
    assertThat(reply.getResult().getOutput().getText()).isEqualTo("done");
  }

  @Test
  void shouldPassRequestWithoutRunContextThrough() {
    // given
    var model = ScriptedChatModel.replying(text("done"));

    // when
    var reply =
        client(model)
            .prompt()
            .user("question")
            .advisors(new RunBudgetAdvisor())
            .call()
            .chatResponse();

    // then
    assertThat(reply.getResult().getOutput().getText()).isEqualTo("done");
  }

  @Test
  void shouldStopRunOnRefusedReply() {
    // given
    var run = run(new RunBudget(5, 10_000, Duration.ofSeconds(10)), nanos);
    var model = ScriptedChatModel.replying(ScriptedChatModel.refusal(), text("never sent"));

    // when
    var reply = ask(model, run, tools, Map.of(), new RunBudgetAdvisor());

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.MODEL_REFUSED);
    assertThat(model.prompts()).hasSize(1);
    assertThat(run.usage().steps()).isEqualTo(1);
    assertThat(reply.hasToolCalls()).isFalse();
  }

  @Test
  void shouldSendOnlyTheStepsLeftWhenMoreCallsRunInParallel() {
    // given
    var run = workflow(new RunBudget(3, 10_000, Duration.ofSeconds(10)));
    var model = new HeldModel(5, withUsage(text("done"), 100, 20));

    // when
    askInParallel(8, model, run);

    // then
    assertThat(model.calls()).isEqualTo(3);
    assertThat(run.stopOutcome()).contains(RunOutcome.STEP_LIMIT);
    assertThat(run.usage().steps()).isEqualTo(3);
    assertThat(run.usage().tokens()).isEqualTo(360);
  }

  @Test
  void shouldKeepTheStepOfAFailedCall() {
    // given
    var run = run(new RunBudget(5, 10_000, Duration.ofSeconds(10)), nanos);
    var model =
        ScriptedChatModel.scripted(Turn.failure(new IllegalStateException("model is down")));

    // when
    var failure = catchThrowable(() -> ask(model, run, tools, Map.of(), new RunBudgetAdvisor()));

    // then
    assertThat(failure).hasMessage("model is down");
    assertThat(run.usage()).isEqualTo(new RunUsage(1, 0, Duration.ZERO));
  }
}
