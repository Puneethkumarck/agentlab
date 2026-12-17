package com.agentlab.research.infrastructure.config;

import static lombok.AccessLevel.PRIVATE;

import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicRetryableException;
import com.anthropic.errors.AnthropicServiceException;
import com.openai.errors.OpenAIIoException;
import com.openai.errors.OpenAIRetryableException;
import com.openai.errors.OpenAIServiceException;
import lombok.NoArgsConstructor;

import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

/** Which model-call failures are transient: retried, and sent to the fallback model (AG-M8). */
@NoArgsConstructor(access = PRIVATE)
final class ModelErrors {

  private static final int REQUEST_TIMEOUT = 408;
  private static final int TOO_MANY_REQUESTS = 429;
  private static final int SERVER_ERROR = 500;

  static boolean isTransient(Throwable error) {
    return switch (error) {
      case AnthropicServiceException service -> transientStatus(service.statusCode());
      case OpenAIServiceException service -> transientStatus(service.statusCode());
      case RestClientResponseException response ->
          transientStatus(response.getStatusCode().value());
      case AnthropicIoException _,
          AnthropicRetryableException _,
          OpenAIIoException _,
          OpenAIRetryableException _,
          ResourceAccessException _ ->
          true;
      default -> false;
    };
  }

  private static boolean transientStatus(int status) {
    return status == REQUEST_TIMEOUT || status == TOO_MANY_REQUESTS || status >= SERVER_ERROR;
  }
}
