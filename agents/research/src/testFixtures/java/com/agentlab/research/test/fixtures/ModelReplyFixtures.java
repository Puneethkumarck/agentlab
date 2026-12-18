package com.agentlab.research.test.fixtures;

import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatResponse;

@NoArgsConstructor(access = PRIVATE)
public final class ModelReplyFixtures {

  public static final String RATE_CALL = "{\"from\":\"NOK\",\"to\":\"EUR\",\"amount\":100}";
  public static final String RATE_ANSWER =
      "{\"answer\":\"100 NOK is 8.51 EUR.\",\"citations\":[0]}";

  public static ChatResponse finalAnswer(String argumentsJson) {
    return toolCall("call-final", "final_answer", argumentsJson);
  }

  public static ChatResponse withUsage(ChatResponse response, int input, int output) {
    return new ChatResponse(
        response.getResults(),
        ChatResponseMetadata.builder().usage(new DefaultUsage(input, output)).build());
  }
}
