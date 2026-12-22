package com.agentlab.regulation.infrastructure.corpus;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.guard.Guard;
import com.agentlab.platform.guard.InjectionMarkerGuard;
import com.agentlab.platform.guard.PiiGuard;
import com.agentlab.platform.masking.PiiMasker;
import com.agentlab.regulation.domain.corpus.Provision;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class MicaGuardsTest {

  private static List<Provision> provisions;

  @BeforeAll
  static void parse() throws IOException {
    provisions =
        new EuActParser().parse("mica", Files.readString(Path.of("corpus/mica-2024-01-09.xhtml")));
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
