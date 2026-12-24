package com.agentlab.regulation.infrastructure.engine;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.lantern;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.application.config.AnswerProperties.Prompt;
import com.agentlab.regulation.application.config.AnswerProperties.Variant;
import com.agentlab.regulation.domain.answer.CitableActs;
import com.agentlab.regulation.domain.answer.Question;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RegulationPromptsTest {

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "v1|- lantern: Lantern Regulation, Regulation on paper lanterns, made up for tests, as of",
        "v2|- lantern: Lantern Regulation, law of Lantern Islands, Regulation on paper lanterns,"
      })
  void shouldListTheActsAsThePromptVersionWritesThem(String version, String line) {
    // given
    var properties =
        new AnswerProperties(
            Variant.GRAPH,
            new Prompt(Map.of(), version, "v1"),
            new AnswerProperties.Tools(4_000, 8, 200),
            new AnswerProperties.OneSearch(20),
            new AnswerProperties.Run(10, 60_000, Duration.ofSeconds(120)));
    var prompts = new RegulationPrompts(new PromptRegistry(), properties);

    // when
    var text =
        prompts.user(
            new Question("Is %KEY% a lamp?", List.of()), new CitableActs(List.of(lantern())));

    // then
    assertThat(text).contains("\n" + line).contains("\nIs %KEY% a lamp?\n");
  }
}
