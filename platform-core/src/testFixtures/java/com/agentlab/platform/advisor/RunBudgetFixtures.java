package com.agentlab.platform.advisor;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

@NoArgsConstructor(access = PRIVATE)
public final class RunBudgetFixtures {

  public static ChatResponse withUsage(ChatResponse response, int input, int output) {
    return new ChatResponse(
        response.getResults(),
        ChatResponseMetadata.builder().usage(new DefaultUsage(input, output)).build());
  }

  public static final class SlowModel implements ChatModel {

    private final AtomicLong nanos;
    private final ChatResponse reply;

    public SlowModel(AtomicLong nanos, ChatResponse reply) {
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
}
