package com.agentlab.platform.model;

import static com.agentlab.platform.model.ModelFixtures.anthropicBadRequest;
import static com.agentlab.platform.model.ModelFixtures.anthropicRateLimit;
import static com.agentlab.platform.model.ModelFixtures.anthropicServerError;
import static com.agentlab.platform.model.ModelFixtures.anthropicUnexpected;
import static com.agentlab.platform.model.ModelFixtures.restClientError;
import static com.agentlab.platform.model.ModelFixtures.restServerError;
import static org.assertj.core.api.Assertions.assertThat;

import com.anthropic.errors.AnthropicIoException;
import com.openai.errors.OpenAIIoException;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;

class ModelErrorsTest {

  static Stream<Arguments> errors() {
    return Stream.of(
        Arguments.of("Anthropic 500", anthropicServerError(500), true),
        Arguments.of("Anthropic 529", anthropicServerError(529), true),
        Arguments.of("Anthropic 429", anthropicRateLimit(), true),
        Arguments.of("Anthropic 408", anthropicUnexpected(408), false),
        Arguments.of("Anthropic 409", anthropicUnexpected(409), false),
        Arguments.of("Anthropic 400", anthropicBadRequest(), false),
        Arguments.of("Anthropic I/O", new AnthropicIoException("timeout"), true),
        Arguments.of(
            "OpenAI 500",
            com.openai.errors.InternalServerException.builder()
                .statusCode(500)
                .headers(com.openai.core.http.Headers.builder().build())
                .build(),
            true),
        Arguments.of("OpenAI I/O", new OpenAIIoException("timeout"), true),
        Arguments.of("RestClient 503", restServerError(HttpStatus.SERVICE_UNAVAILABLE), true),
        Arguments.of("RestClient 429", restClientError(HttpStatus.TOO_MANY_REQUESTS), true),
        Arguments.of("RestClient 404", restClientError(HttpStatus.NOT_FOUND), false),
        Arguments.of("RestClient timeout", new ResourceAccessException("timed out"), true),
        Arguments.of("Spring AI transient", new TransientAiException("HTTP 503"), true),
        Arguments.of("Spring AI non-transient", new NonTransientAiException("HTTP 400"), false),
        Arguments.of("Other", new IllegalStateException("bug"), false));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("errors")
  void shouldRetryAndFallBackOnlyOnTransientErrors(String name, Throwable error, boolean expected) {
    // when
    var transientError = ModelErrors.isTransient(error);

    // then
    assertThat(transientError).isEqualTo(expected);
  }

  @Test
  void shouldClassifyRestClientErrorsWithoutTheOpenAiSdk() {
    // given
    var rules = ModelErrors.rulesFor(new FilteredClassLoader("com.openai"));

    // when
    var transientError = rules.test(restServerError(HttpStatus.SERVICE_UNAVAILABLE));

    // then
    assertThat(transientError).isTrue();
  }

  @Test
  void shouldNotLoadTheOpenAiRuleWithoutTheOpenAiSdk() {
    // given
    var rules = ModelErrors.rulesFor(new FilteredClassLoader("com.openai"));

    // when
    var transientError = rules.test(new OpenAIIoException("timeout"));

    // then
    assertThat(transientError).isFalse();
  }
}
