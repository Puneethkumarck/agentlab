package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.advisor.ModelReplies;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

record LateReply(AssistantMessage message, String finishReason, int tokens) {

  static LateReply of(ChatResponse reply) {
    var result = reply.getResults().getFirst();
    return new LateReply(
        result.getOutput(),
        Objects.requireNonNullElse(result.getMetadata().getFinishReason(), ""),
        Math.toIntExact(ModelReplies.tokens(reply)));
  }

  static Optional<LateReply> read(List<?> saved) {
    return saved.isEmpty()
        ? Optional.empty()
        : Optional.of(
            new LateReply(
                (AssistantMessage) saved.get(0), (String) saved.get(1), (Integer) saved.get(2)));
  }

  List<Object> toSave() {
    return List.of(message, finishReason, tokens);
  }

  ChatResponse toResponse() {
    var metadata = ChatGenerationMetadata.builder().finishReason(finishReason).build();
    return new ChatResponse(
        List.of(new Generation(message, metadata)),
        ChatResponseMetadata.builder().usage(new DefaultUsage(0, 0, tokens)).build());
  }
}
