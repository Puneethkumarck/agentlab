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
    var reply = response.chatResponse();
    var model = ModelReplies.model(request.prompt(), reply);
    if (run == null || model.isEmpty()) {
      return response;
    }
    run.recordCall(new ModelCall(model.get(), ModelReplies.usage(reply)));
    return response.mutate().context(ModelReplies.ANSWERED_BY, model.get()).build();
  }

  static RuntimeException unchecked(Throwable failure) {
    return failure instanceof RuntimeException unchecked
        ? unchecked
        : new IllegalStateException("Model call failed", failure);
  }
}
