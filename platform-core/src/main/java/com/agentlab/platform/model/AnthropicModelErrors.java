package com.agentlab.platform.model;

import static lombok.AccessLevel.PRIVATE;

import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
final class AnthropicModelErrors {

  static boolean isTransient(Throwable error) {
    return switch (error) {
      case AnthropicServiceException service -> ModelErrors.isTransientStatus(service.statusCode());
      case AnthropicIoException _ -> true;
      default -> false;
    };
  }
}
