package com.agentlab.regulation.infrastructure.corpus;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.guard.Guard;
import com.agentlab.platform.guard.InjectionMarkerGuard;
import com.agentlab.platform.guard.PiiGuard;
import com.agentlab.platform.masking.PiiMasker;
import com.agentlab.regulation.application.config.CorpusProperties;
import com.agentlab.regulation.domain.corpus.Provision;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;

class CorpusGuardsTest {

  private static List<Provision> provisions;

  @BeforeAll
  static void read() {
    provisions =
        new CorpusFolderAdapter(
                new CorpusProperties(Path.of("corpus")),
                new EuActParser(),
                new EuDivisionParser(),
                Mappers.getMapper(ManifestMapper.class))
            .read().stream().flatMap(act -> act.provisions().stream()).toList();
  }

  static Stream<Guard> guards() {
    return Stream.of(new PiiGuard(), new InjectionMarkerGuard());
  }

  @ParameterizedTest
  @MethodSource("guards")
  void shouldFindNothingInTheLaw(Guard guard) {
    // when
    var tripped =
        provisions.stream().filter(provision -> guard.check(provision.text()).isPresent());

    // then
    assertThat(tripped.map(provision -> provision.address().toString())).isEmpty();
  }

  @Test
  void shouldLeaveTheLawUnmasked() {
    // when
    var masked = provisions.stream().map(provision -> PiiMasker.mask(provision.text()));

    // then
    assertThat(masked).containsExactlyElementsOf(provisions.stream().map(Provision::text).toList());
  }

  @ParameterizedTest
  @MethodSource("guards")
  void shouldFindNothingInTheEvalQuestions(Guard guard) {
    // given
    var questions =
        EvalDatasets.load(Path.of("evals/questions.yaml")).cases().stream().map(EvalCase::question);

    // when
    var tripped = questions.filter(question -> guard.check(question).isPresent());

    // then
    assertThat(tripped).isEmpty();
  }
}
