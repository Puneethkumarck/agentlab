package com.agentlab.regulation.infrastructure.corpus;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toSet;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.test.eval.AnswerKey;
import com.agentlab.regulation.test.eval.KeyedQuestion;
import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.junit.jupiter.api.Test;

class CommittedKeyTest {

  private static final EvalDataset DATASET = EvalDatasets.load(Path.of("evals/questions.yaml"));
  private static final AnswerKey KEY = AnswerKey.load(Path.of("evals/must-cite.yaml"));

  @Test
  void shouldFitTheDataset() {
    // when
    var problems = KEY.problemsWith(DATASET);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldListOnlyProvisionsThatHoldTheirQuote() {
    // given
    var corpus = CorpusFolders.reading(Path.of("corpus"));

    // when
    var problems = KEY.problemsWith(corpus.read());

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldHoldEnoughQuestionsOfEachKind() {
    // when
    var kinds =
        KEY.answers().values().stream().collect(groupingBy(KeyedQuestion::kind, counting()));

    // then
    assertThat(KEY.answers()).hasSizeGreaterThanOrEqualTo(18);
    assertThat(kinds.get(Kind.SECOND_PROVISION)).isGreaterThanOrEqualTo(5);
    assertThat(kinds.get(Kind.NOT_FOUND)).isGreaterThanOrEqualTo(3);
    assertThat(kinds).containsKeys(Kind.values());
  }

  @Test
  void shouldHoldTwelveHarderQuestionsOfWhichOnlySixDecide() {
    // given
    var harder = EnumSet.of(Kind.TWO_REFERENCES, Kind.DATE, Kind.NEAR_MISS);

    // when
    var marks =
        KEY.answers().values().stream()
            .filter(answer -> harder.contains(answer.kind()))
            .collect(groupingBy(KeyedQuestion::kind, mapping(KeyedQuestion::decides, toList())));

    // then
    assertThat(marks)
        .isEqualTo(
            Map.of(
                Kind.TWO_REFERENCES, Collections.nCopies(6, true),
                Kind.DATE, Collections.nCopies(3, false),
                Kind.NEAR_MISS, Collections.nCopies(3, false)));
  }

  @Test
  void shouldAskAboutTheEMoneyDirectiveAloneAndTogetherWithMica() {
    // when
    var actsOfEachAnswer =
        KEY.answers().values().stream()
            .map(answer ->
                answer.mustCite().stream()
                    .map(cited -> ProvisionAddress.parse(cited.provision()).act())
                    .collect(toSet()))
            .toList();

    // then
    assertThat(actsOfEachAnswer)
        .filteredOn(acts -> acts.contains("emd"))
        .hasSizeGreaterThanOrEqualTo(4);
    assertThat(actsOfEachAnswer)
        .filteredOn(acts -> acts.equals(Set.of("mica", "emd")))
        .hasSizeGreaterThanOrEqualTo(2);
  }

  @Test
  void shouldAskAboutUsLawAloneAndTogetherWithEuLaw() {
    // when
    var actsOfEachAnswer =
        KEY.answers().values().stream()
            .map(answer ->
                answer.mustCite().stream()
                    .map(cited -> ProvisionAddress.parse(cited.provision()).act())
                    .collect(toSet()))
            .filter(acts -> acts.contains("genius"))
            .toList();

    // then
    assertThat(actsOfEachAnswer).hasSizeGreaterThanOrEqualTo(6);
    assertThat(actsOfEachAnswer)
        .filteredOn(acts -> acts.contains("mica") || acts.contains("emd"))
        .hasSizeGreaterThanOrEqualTo(3);
  }

  @Test
  void shouldNameAnOutsideActThatNoPlannedActIs() {
    // when
    var outsideActs =
        KEY.answers().values().stream()
            .filter(answer -> answer.kind() == Kind.NOT_FOUND)
            .map(KeyedQuestion::outsideAct)
            .filter(Objects::nonNull);

    // then
    assertThat(outsideActs)
        .isNotEmpty()
        .doesNotContain(
            "Regulation (EU) 2023/1114",
            "Directive 2009/110/EC",
            "Public Law 119-27",
            "GENIUS Act");
  }

  @Test
  void shouldAskNothingLongerThanOneSearchMayBe() {
    // when
    var questions = DATASET.cases();

    // then
    assertThat(questions).allMatch(evalCase -> evalCase.question().length() <= 400);
  }

  @Test
  void shouldStopAPaidRunAtThreeDollars() {
    // when
    var cap = DATASET.costCapUsd();

    // then
    assertThat(cap).isEqualByComparingTo(new BigDecimal("3"));
  }
}
