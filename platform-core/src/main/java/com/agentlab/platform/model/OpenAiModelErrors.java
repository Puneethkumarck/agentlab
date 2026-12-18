package com.agentlab.platform.model;

import static lombok.AccessLevel.PRIVATE;

import com.openai.errors.OpenAIIoException;
import com.openai.errors.OpenAIServiceException;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
final class OpenAiModelErrors {

  static boolean isTransient(Throwable error) {
    return switch (error) {
      case OpenAIServiceException service -> ModelErrors.isTransientStatus(service.statusCode());
      case OpenAIIoException _ -> true;
      default -> false;
    };
  }
}
