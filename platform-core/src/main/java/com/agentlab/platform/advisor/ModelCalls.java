package com.agentlab.platform.advisor;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.ModelCall;
import com.agentlab.platform.run.RunContext;

import lombok.NoArgsConstructor;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;

@NoArgsConstructor(access = PRIVATE)
final class ModelCalls {

  static ChatClientResponse recorded(
      @Nullable RunContext run, ChatClientRequest request, ChatClientResponse response) {
    if (run != null) {
      var reply = response.chatResponse();
      ModelReplies.model(request.prompt(), reply)
          .ifPresent(model -> run.recordCall(new ModelCall(model, ModelReplies.usage(reply))));
    }
    return response;
  }

  static RuntimeException unchecked(Throwable failure) {
    return failure instanceof RuntimeException unchecked
        ? unchecked
        : new IllegalStateException("Model call failed", failure);
  }
}
