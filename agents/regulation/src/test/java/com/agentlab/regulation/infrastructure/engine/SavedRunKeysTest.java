package com.agentlab.regulation.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.search.ProvisionLookup;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SavedRunKeysTest {

  private static final Question QUESTION = new Question("Why?", List.of("bells", "lamps"));

  @Mock private RegulationPrompts prompts;
  @Mock private ModelOptionsFactory options;
  @Mock private ProvisionLookup lookup;
  @InjectMocks private SavedRunKeys keys;

  @BeforeEach
  void useTheFirstVersions() {
    given(options.modelId()).willReturn("model-1");
    given(prompts.versions()).willReturn("prompt@v1");
    given(lookup.corpusHash()).willReturn("corpus-1");
  }

  @ParameterizedTest
  @CsvSource({
    "model-1,prompt@v1,corpus-1,true",
    "model-2,prompt@v1,corpus-1,false",
    "model-1,prompt@v2,corpus-1,false",
    "model-1,prompt@v1,corpus-2,false"
  })
  void shouldNoticeAnotherModelPromptOrCorpus(
      String model, String prompt, String corpus, boolean same) {
    // given
    var before = keys.of("my-run", QUESTION);
    given(options.modelId()).willReturn(model);
    given(prompts.versions()).willReturn(prompt);
    given(lookup.corpusHash()).willReturn(corpus);

    // when
    var now = keys.of("my-run", QUESTION);

    // then
    assertThat(now.hasTheVersionsOf(before)).isEqualTo(same);
    assertThat(now.asksTheSameAs(before)).isTrue();
  }

  @Test
  void shouldNotMindTheOrderOfTheActs() {
    // given
    var before = keys.of("my-run", QUESTION);

    // when
    var now = keys.of("my-run", new Question("Why?", List.of("lamps", "bells")));

    // then
    assertThat(now).isEqualTo(before);
  }

  @Test
  void shouldTellQuestionsAboutOtherActsApart() {
    // given
    var before = keys.of("my-run", QUESTION);

    // when
    var now = keys.of("my-run", new Question("Why?", List.of("bells")));

    // then
    assertThat(now.asksTheSameAs(before)).isFalse();
  }
}
