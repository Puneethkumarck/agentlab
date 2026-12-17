package com.agentlab.platform.test.model;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

public final class ScriptedChatModel implements ChatModel {

  private final Deque<ChatResponse> script;
  private final List<Prompt> prompts = new CopyOnWriteArrayList<>();

  private ScriptedChatModel(List<ChatResponse> responses) {
    this.script = new ArrayDeque<>(responses);
  }

  public static ScriptedChatModel replying(ChatResponse... responses) {
    return new ScriptedChatModel(Arrays.asList(responses));
  }

  public static ScriptedChatModel replying(List<ChatResponse> responses) {
    return new ScriptedChatModel(responses);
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

  private static ChatResponse reply(AssistantMessage message) {
    return new ChatResponse(List.of(new Generation(message)));
  }

  @Override
  public synchronized ChatResponse call(Prompt prompt) {
    prompts.add(prompt);
    var response = script.poll();
    if (response == null) {
      throw new ScriptExhaustedException(prompts.size());
    }
    return response;
  }

  @Override
  public ChatOptions getOptions() {
    return ToolCallingChatOptions.builder().build();
  }

  public List<Prompt> prompts() {
    return List.copyOf(prompts);
  }
}
