package com.agentlab.regulation.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.regulation.domain.search.ProvisionLookup;

import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RunVersionsTest {

  @Mock private RegulationPrompts prompts;
  @Mock private ModelOptionsFactory options;
  @Mock private ProvisionLookup lookup;
  @InjectMocks private RunVersions versions;

  @ParameterizedTest
  @CsvSource({
    "model-1,spare-1,prompt@v1,corpus-1,true",
    "model-2,spare-1,prompt@v1,corpus-1,false",
    "model-1,spare-2,prompt@v1,corpus-1,false",
    "model-1,spare-1,prompt@v2,corpus-1,false",
    "model-1,spare-1,prompt@v1,corpus-2,false"
  })
  void shouldNoticeAnotherModelPromptOrCorpus(
      String model, String fallback, String prompt, String corpus, boolean same) {
    // given
    given(options.modelId()).willReturn("model-1", model);
    given(options.fallbackId()).willReturn("spare-1", fallback);
    given(prompts.versions()).willReturn("prompt@v1", prompt);
    given(lookup.corpusHash()).willReturn("corpus-1", corpus);
    var before = versions.inUse();

    // when
    var now = versions.inUse();

    // then
    assertThat(now.equals(before)).isEqualTo(same);
  }
}
