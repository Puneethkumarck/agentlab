package com.agentlab.platform.advisor;

import static com.agentlab.platform.run.RunFixtures.GOAL;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCalls;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.model.ScriptedChatModel;

import io.micrometer.observation.ObservationRegistry;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.tool.metadata.ToolMetadata;

class RunBudgetAdvisorTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final List<String> toolInputs = new CopyOnWriteArrayList<>();
  private final AtomicLong nanos = new AtomicLong();

  @Test
  void shouldRefuseModelCallBeyondStepCap() {
    // given
    var run = run(new RunBudget(2, 10_000, Duration.ofSeconds(10)));
    var model =
        ScriptedChatModel.replying(
            toolCall("c1", "search", "{\"q\":\"a\"}"),
            toolCall("c2", "search", "{\"q\":\"b\"}"),
            text("never sent"));

    // when
    var reply = call(model, run);

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.STEP_LIMIT);
    assertThat(model.prompts()).hasSize(2);
    assertThat(toolInputs).containsExactly("{\"q\":\"a\"}", "{\"q\":\"b\"}");
    assertThat(reply.hasToolCalls()).isFalse();
  }

  @Test
  void shouldStopAfterReplyOverTokenBudgetWithoutRunningItsTools() {
    // given
    var run = run(new RunBudget(5, 1_000, Duration.ofSeconds(10)));
    var model =
        ScriptedChatModel.replying(withUsage(toolCall("c1", "search", "{\"q\":\"a\"}"), 900, 200));

    // when
    var reply = call(model, run);

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.BUDGET_EXHAUSTED);
    assertThat(run.usage().tokens()).isEqualTo(1_100);
    assertThat(toolInputs).isEmpty();
    assertThat(reply.hasToolCalls()).isFalse();
  }

  @Test
  void shouldStopAfterReplyPastTimeout() {
    // given
    var run = run(new RunBudget(5, 1_000, Duration.ofSeconds(1)));
    var model = new SlowModel(nanos, toolCall("c1", "search", "{\"q\":\"a\"}"));

    // when
    call(model, run);

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.TIMEOUT);
    assertThat(toolInputs).isEmpty();
  }

  @Test
  void shouldStagnateOnSameCallsWithReorderedJsonArguments() {
    // given
    var run = run(new RunBudget(5, 10_000, Duration.ofSeconds(10)));
    var model =
        ScriptedChatModel.replying(
            toolCalls(
                new ToolCall("c1", "function", "search", "{\"q\":\"a\",\"n\":1}"),
                new ToolCall("c2", "function", "search", "{}")),
            toolCalls(
                new ToolCall("c3", "function", "search", "{}"),
                new ToolCall("c4", "function", "search", "{ \"n\": 1, \"q\": \"a\" }")));

    // when
    call(model, run);

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.STAGNATED);
    assertThat(model.prompts()).hasSize(2);
    assertThat(toolInputs).containsExactly("{\"q\":\"a\",\"n\":1}", "{}");
  }

  @Test
  void shouldCountParallelToolCallsAsOneStep() {
    // given
    var run = run(new RunBudget(5, 10_000, Duration.ofSeconds(10)));
    var model =
        ScriptedChatModel.replying(
            toolCalls(
                new ToolCall("c1", "function", "search", "{\"q\":\"a\"}"),
                new ToolCall("c2", "function", "search", "{\"q\":\"b\"}")),
            text("done"));
    call(model, run);

    // when
    var usage = run.usage();

    // then
    assertThat(usage.steps()).isEqualTo(2);
  }

  @Test
  void shouldLetGoalToolEndRunOnItsLastStep() {
    // given
    var run = run(new RunBudget(2, 10_000, Duration.ofSeconds(10)));
    var model =
        ScriptedChatModel.replying(
            toolCall("c1", "search", "{\"q\":\"a\"}"), toolCall("c2", GOAL, "{\"answer\":\"x\"}"));

    // when
    call(model, run);

    // then
    assertThat(run.stopOutcome()).isEmpty();
    assertThat(toolInputs).containsExactly("{\"q\":\"a\"}", "{\"answer\":\"x\"}");
  }

  @Test
  void shouldCountReplyWithoutUsageAsZeroTokens() {
    // given
    var run = run(new RunBudget(5, 10, Duration.ofSeconds(10)));
    var model = ScriptedChatModel.replying(text("done"));

    // when
    var reply = call(model, run);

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

  private RunContext run(RunBudget budget) {
    return new RunContext(RunId.random(), budget, GOAL, nanos::get);
  }

  private ChatResponse call(ChatModel model, RunContext run) {
    return client(model)
        .prompt()
        .user("question")
        .tools(tool("search"), tool(GOAL))
        .toolContext(Map.of(RunContext.KEY, run))
        .advisors(new RunBudgetAdvisor())
        .call()
        .chatResponse();
  }

  private ChatClient client(ChatModel model) {
    return ChatClient.builder(
            model,
            ObservationRegistry.NOOP,
            null,
            null,
            ToolCallingAdvisor.builder().toolCallingManager(ToolCallingManager.builder().build()))
        .build();
  }

  private ToolCallback tool(String name) {
    return FunctionToolCallback.<Map<String, Object>, String>builder(
            name,
            (input, context) -> {
              toolInputs.add(input.isEmpty() ? "{}" : json(input));
              return "ok";
            })
        .inputType(Map.class)
        .toolMetadata(ToolMetadata.builder().returnDirect(GOAL.equals(name)).build())
        .build();
  }

  private static String json(Map<String, Object> input) {
    return JSON.writeValueAsString(input);
  }

  private static ChatResponse withUsage(ChatResponse response, int input, int output) {
    return new ChatResponse(
        response.getResults(),
        ChatResponseMetadata.builder().usage(new DefaultUsage(input, output)).build());
  }

  private static final class SlowModel implements ChatModel {

    private final AtomicLong nanos;
    private final ChatResponse reply;

    SlowModel(AtomicLong nanos, ChatResponse reply) {
      this.nanos = nanos;
      this.reply = reply;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
      nanos.addAndGet(Duration.ofMillis(1_500).toNanos());
      return reply;
    }

    @Override
    public ChatOptions getOptions() {
      return ToolCallingChatOptions.builder().build();
    }
  }

  @Test
  void shouldStopRunOnRefusedReply() {
    // given
    var run = run(new RunBudget(5, 10_000, Duration.ofSeconds(10)));
    var model = ScriptedChatModel.replying(ScriptedChatModel.refusal(), text("never sent"));

    // when
    var reply = call(model, run);

    // then
    assertThat(run.stopOutcome()).contains(RunOutcome.MODEL_REFUSED);
    assertThat(model.prompts()).hasSize(1);
    assertThat(run.usage().steps()).isEqualTo(1);
    assertThat(reply.hasToolCalls()).isFalse();
  }
}
