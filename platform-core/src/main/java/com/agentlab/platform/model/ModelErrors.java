package com.agentlab.platform.model;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.function.Predicate;

import org.springframework.ai.retry.TransientAiException;
import org.springframework.util.ClassUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

@NoArgsConstructor(access = PRIVATE)
public final class ModelErrors {

  private static final String ANTHROPIC_SDK = "com.anthropic.errors.AnthropicServiceException";
  private static final String OPENAI_SDK = "com.openai.errors.OpenAIServiceException";
  private static final Predicate<Throwable> RULES = rulesFor(ModelErrors.class.getClassLoader());

  public static boolean isTransient(Throwable error) {
    return RULES.test(error);
  }

  static Predicate<Throwable> rulesFor(ClassLoader classLoader) {
    var rules = new ArrayList<Predicate<Throwable>>();
    rules.add(ModelErrors::isTransientHttpError);
    if (ClassUtils.isPresent(ANTHROPIC_SDK, classLoader)) {
      rules.add(AnthropicModelErrors::isTransient);
    }
    if (ClassUtils.isPresent(OPENAI_SDK, classLoader)) {
      rules.add(OpenAiModelErrors::isTransient);
    }
    return error -> rules.stream().anyMatch(rule -> rule.test(error));
  }

  static boolean isTransientStatus(int status) {
    return status == 429 || status >= 500;
  }

  private static boolean isTransientHttpError(Throwable error) {
    return switch (error) {
      case RestClientResponseException response ->
          isTransientStatus(response.getStatusCode().value());
      case TransientAiException _, ResourceAccessException _ -> true;
      default -> false;
    };
  }
}
