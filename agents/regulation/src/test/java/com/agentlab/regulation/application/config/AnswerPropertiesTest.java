package com.agentlab.regulation.application.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.regulation.application.config.AnswerProperties.Prompt;
import com.agentlab.regulation.application.config.AnswerProperties.Run;
import com.agentlab.regulation.application.config.AnswerProperties.Tools;

import java.time.Duration;
import java.util.stream.Stream;

import jakarta.validation.Validation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AnswerPropertiesTest {

  private static final Prompt PROMPT = new Prompt("v1", "v1");
  private static final Tools TOOLS = new Tools(4_000, 8, 200);
  private static final Run RUN = new Run(10, 60_000, Duration.ofSeconds(120));

  @ParameterizedTest
  @MethodSource
  void shouldRefuseSettingsWithAMissingGroup(AnswerProperties properties, String missing) {
    // given
    var validator = Validation.buildDefaultValidatorFactory().getValidator();

    // when
    var violations = validator.validate(properties);

    // then
    assertThat(violations)
        .extracting(violation -> violation.getPropertyPath().toString())
        .containsExactly(missing);
  }

  static Stream<Arguments> shouldRefuseSettingsWithAMissingGroup() {
    return Stream.of(
        arguments(new AnswerProperties(null, TOOLS, RUN), "prompt"),
        arguments(new AnswerProperties(new Prompt(" ", "v1"), TOOLS, RUN), "prompt.systemVersion"),
        arguments(new AnswerProperties(PROMPT, null, RUN), "tools"),
        arguments(new AnswerProperties(PROMPT, TOOLS, null), "run"));
  }
}
