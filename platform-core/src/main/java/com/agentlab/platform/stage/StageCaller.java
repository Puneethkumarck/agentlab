package com.agentlab.platform.stage;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.advisor.ModelReplies;
import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.advisor.ScreeningModelAdvisor;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.prompt.VersionedPrompt;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.run.SavedStage;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.model.tool.StructuredOutputChatOptions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.beans.PropertyAccessorFactory;

@Slf4j
public final class StageCaller {

  public static final String STAGE_KEY = "agentlab-stage";

  private static final String PROBLEMS_PLACEHOLDER = "{problems}";
  private static final String REFUSED = "the model refused";
  private static final int HIGHEST_RAISED_LIMIT = 20_000;
  private static final List<String> FORBIDDEN_OPTIONS =
      List.of("toolChoice", "webSearchTool", "skillContainer", "temperature", "topP", "topK");
  private static final VersionedPrompt REPAIR = new PromptRegistry().load("stage-repair", "v1");

  private final ChatClient client;
  private final StructuredOutputChatOptions options;

  public StageCaller(
      ChatClient.Builder client,
      ModelFallbackAdvisor fallback,
      GuardAdvisor guard,
      ChatOptions options) {
    this(client, guard, fallback, options);
  }

  public StageCaller(
      ChatClient.Builder client,
      ScreeningModelAdvisor screening,
      GuardAdvisor guard,
      ChatOptions options) {
    this(client, guard, screening, options);
  }

  private StageCaller(
      ChatClient.Builder client, GuardAdvisor guard, CallAdvisor model, ChatOptions options) {
    this.options = usable(options);
    this.client = client.clone().defaultAdvisors(guard, new RunBudgetAdvisor(), model).build();
  }

  public <T> StageReply<T> call(
      RunContext run, List<Message> messages, StageInput input, StageOutput<T> output) {
    return call(run, messages, input, output, CheckpointInput.of(input, messages), Map.of());
  }

  public <T> Optional<T> saved(
      RunContext run, List<Message> messages, StageInput input, StageOutput<T> output) {
    return saved(run, output, CheckpointInput.of(input, messages));
  }

  public <T> StageReply<T> vote(
      RunContext run, List<Message> messages, StageInput input, int number, StageOutput<T> output) {
    var checkpointInput = CheckpointInput.of(input, messages) + " vote=" + number;
    return call(
        run, messages, input, output, checkpointInput, Map.of(RunBudgetAdvisor.VOTE_KEY, number));
  }

  private <T> StageReply<T> call(
      RunContext run,
      List<Message> messages,
      StageInput input,
      StageOutput<T> output,
      String checkpointInput,
      Map<String, Object> marks) {
    var saved = saved(run, output, checkpointInput);
    if (saved.isPresent()) {
      return new StageReply.Valid<>(saved.get());
    }
    var named = StageHeaders.name(options, output.stage(), input);
    var context = new HashMap<>(marks);
    context.put(RunContext.KEY, run);
    context.put(STAGE_KEY, output.stage());
    var first = ask(context, messages, named, output, named.getMaxTokens());
    var reply = read(run, first, checkpointInput, output);
    if (!(reply instanceof StageReply.Invalid<T> invalid)
        || ModelReplies.refused(first.chatResponse())) {
      return reply;
    }
    log.info(
        "run {} stage {} reply invalid, repairing with {} {}: {} problems",
        run.id(),
        output.stage(),
        REPAIR.id(),
        REPAIR.version(),
        invalid.problems().size());
    var limit = options.getMaxTokens();
    var repairLimit = ModelReplies.cutOff(first.chatResponse()) ? raised(limit) : limit;
    var repair = repair(messages, first.chatResponse(), invalid.problems());
    var second = ask(context, repair, named, output, repairLimit);
    return read(run, second, checkpointInput, output);
  }

  private static <T> Optional<T> saved(
      RunContext run, StageOutput<T> output, String checkpointInput) {
    var saved = run.outputs().find(output.stage(), checkpointInput).map(output::readText);
    if (saved.isPresent() && saved.get() instanceof StageReply.Valid<T>(var value)) {
      log.info("run {} stage {} taken from its checkpoint", run.id(), output.stage());
      return Optional.of(value);
    }
    return Optional.empty();
  }

  private ChatClientResponse ask(
      Map<String, Object> context,
      List<Message> messages,
      StructuredOutputChatOptions named,
      StageOutput<?> output,
      @Nullable Integer maxTokens) {
    return client
        .prompt()
        .messages(messages)
        .options(named.mutate().outputSchema(output.schema()).maxTokens(maxTokens))
        .toolContext(context)
        .call()
        .chatClientResponse();
  }

  private <T> StageReply<T> read(
      RunContext run, ChatClientResponse response, String input, StageOutput<T> output) {
    var stop = run.stopOutcome();
    if (stop.isPresent() && stop.get() != RunOutcome.TIMEOUT) {
      return new StageReply.Stopped<>(stop.get());
    }
    var reply = response.chatResponse();
    if (ModelReplies.refused(reply)) {
      return stop.isPresent()
          ? new StageReply.Stopped<>(stop.get())
          : new StageReply.Invalid<>(List.of(REFUSED));
    }
    var read = output.read(reply);
    if (read instanceof StageReply.Valid<T>) {
      save(run, response, input, output);
    }
    return stop.isPresent() ? new StageReply.Stopped<>(stop.get()) : read;
  }

  private void save(
      RunContext run, ChatClientResponse response, String input, StageOutput<?> output) {
    var pinned = Objects.requireNonNullElse(options.getModel(), "");
    var model =
        response.context().get(ModelReplies.ANSWERED_BY) instanceof String answeredBy
            ? answeredBy
            : pinned;
    ModelReplies.output(response.chatResponse())
        .map(AssistantMessage::getText)
        .ifPresent(text ->
            run.outputs()
                .save(new SavedStage(output.stage(), input, model, text), run.paidUsage()));
  }

  private static List<Message> repair(
      List<Message> messages, @Nullable ChatResponse reply, List<String> problems) {
    var repaired = new ArrayList<>(messages);
    ModelReplies.output(reply).ifPresent(repaired::add);
    var listed = problems.stream().map(problem -> "- " + problem).collect(Collectors.joining("\n"));
    repaired.add(new UserMessage(REPAIR.text().replace(PROBLEMS_PLACEHOLDER, listed)));
    return List.copyOf(repaired);
  }

  private static @Nullable Integer raised(@Nullable Integer limit) {
    return limit == null || limit >= HIGHEST_RAISED_LIMIT
        ? limit
        : Integer.valueOf(Math.min(2 * limit, HIGHEST_RAISED_LIMIT));
  }

  private static StructuredOutputChatOptions usable(ChatOptions options) {
    if (!(options instanceof StructuredOutputChatOptions structured)
        || !(options instanceof ToolCallingChatOptions tools)) {
      throw new IllegalArgumentException(
          "A stage's options cannot carry an output schema and the run: "
              + options.getClass().getSimpleName());
    }
    if (tools.getToolCallbacks() != null && !tools.getToolCallbacks().isEmpty()) {
      throw new IllegalArgumentException("A stage offers no tools, but its options name some");
    }
    var properties = PropertyAccessorFactory.forBeanPropertyAccess(options);
    FORBIDDEN_OPTIONS.stream()
        .filter(name ->
            properties.isReadableProperty(name) && properties.getPropertyValue(name) != null)
        .findFirst()
        .ifPresent(name -> {
          throw new IllegalArgumentException("A stage's options cannot set " + name);
        });
    return structured;
  }
}
