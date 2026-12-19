package com.agentlab.repodesk.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PromptCopyGuardTest {

  @Mock private AnswerPrompts prompts;

  @ParameterizedTest
  @CsvSource({"3, 23, true", "3, 22, false", "0, 30, true", "0, 0, false"})
  void shouldRefuseTwentyWordsOfThePromptInARow(int from, int to, boolean refused) {
    // given
    given(prompts.system())
        .willReturn(
            IntStream.range(0, 30)
                .mapToObj(word -> "Word" + word)
                .collect(Collectors.joining(" ")));
    var copied =
        IntStream.range(from, to)
            .mapToObj(word -> "word" + word)
            .collect(Collectors.joining(",\n"));

    // when
    var rule = new PromptCopyGuard(prompts).check("It says: " + copied + " and more");

    // then
    assertThat(rule.isPresent()).isEqualTo(refused);
  }

  @Test
  void shouldNameItsRule() {
    // given
    var prompt = "one ".repeat(20);
    given(prompts.system()).willReturn(prompt);

    // when
    var rule = new PromptCopyGuard(prompts).check(prompt);

    // then
    assertThat(rule).contains("system-prompt-passage");
  }
}
