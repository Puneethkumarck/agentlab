package com.agentlab.platform.test.model;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

public final class ScriptedChatModel implements ChatModel {

  public static final String REFUSAL = "refusal";
  public static final String MAX_TOKENS = "max_tokens";

  private final Deque<Turn> script;
  private final List<Prompt> prompts = new CopyOnWriteArrayList<>();

  private ScriptedChatModel(List<Turn> turns) {
    this.script = new ArrayDeque<>(turns);
  }

  public static ScriptedChatModel replying(ChatResponse... responses) {
    return replying(Arrays.asList(responses));
  }

  public static ScriptedChatModel replying(List<ChatResponse> responses) {
    return new ScriptedChatModel(responses.stream().map(Turn::of).toList());
  }

  public static ScriptedChatModel scripted(Turn... turns) {
    return new ScriptedChatModel(Arrays.asList(turns));
  }

  public record Turn(@Nullable ChatResponse reply, @Nullable RuntimeException failure) {

    public static Turn of(ChatResponse reply) {
      return new Turn(reply, null);
    }

    public static Turn failure(RuntimeException failure) {
      return new Turn(null, failure);
    }

    ChatResponse play() {
      if (failure != null) {
        throw failure;
      }
      return Objects.requireNonNull(reply);
    }
  }

  public static ChatResponse toolCall(String id, String name, String argumentsJson) {
    return toolCalls(new ToolCall(id, "function", name, argumentsJson));
  }

  public static ChatResponse toolCalls(ToolCall... calls) {
    return reply(AssistantMessage.builder().content("").toolCalls(List.of(calls)).build());
  }

  public static ChatResponse text(String text) {
    return reply(AssistantMessage.builder().content(text).build());
  }

  public static ChatResponse refusal() {
    return finished("", REFUSAL);
  }

  public static ChatResponse cutOff(String text) {
    return finished(text, MAX_TOKENS);
  }

  private static ChatResponse finished(String text, String reason) {
    return new ChatResponse(
        List.of(
            new Generation(
                AssistantMessage.builder().content(text).build(),
                ChatGenerationMetadata.builder().finishReason(reason).build())));
  }

  private static ChatResponse reply(AssistantMessage message) {
    return new ChatResponse(List.of(new Generation(message)));
  }

  @Override
  public synchronized ChatResponse call(Prompt prompt) {
    prompts.add(prompt);
    var turn = script.poll();
    if (turn == null) {
      throw new ScriptExhaustedException(prompts.size());
    }
    return turn.play();
  }

  @Override
  public ChatOptions getOptions() {
    return ToolCallingChatOptions.builder().build();
  }

  public List<Prompt> prompts() {
    return List.copyOf(prompts);
  }
}
