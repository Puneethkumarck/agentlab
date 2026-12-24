package com.agentlab.regulation.test.eval;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDatasets;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NamedJurisdictionTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Does MiCA cover it?",
        "Is it allowed in the EU?",
        "May it sell to Americans?",
        "Does it need EUR 350 000?",
        "How many euros does it need?",
        "What happens in each member state?",
        "What does EBA decide?",
        "May it hold my yen?",
        "What licence is needed in Singapore?"
      })
  void shouldSeeTheNameOfACountryAUnionACurrencyAnAuthorityOrAnAct(String question) {
    // when
    var names = NamedJurisdiction.in(question);

    // then
    assertThat(names).isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"May a neutral keeper use us as a museum?", "What about a dollar stablecoin?"})
  void shouldSeeNoneInOtherWords(String question) {
    // when
    var names = NamedJurisdiction.in(question);

    // then
    assertThat(names).isFalse();
  }

  @Test
  void shouldFindTheCommittedQuestionsThatNameNone() {
    // given
    var questions = EvalDatasets.load(Path.of("evals/questions.yaml")).cases();

    // when
    var unnamed =
        questions.stream()
            .filter(question -> !NamedJurisdiction.in(question.question()))
            .map(EvalCase::id)
            .toList();

    // then
    assertThat(unnamed)
        .containsExactlyInAnyOrder(
            "emt-interest",
            "emt-redemption",
            "art-reserve",
            "change-of-mind",
            "custody-loss",
            "emt-deposits",
            "define-art",
            "define-retail-holder",
            "emt-cash-in-fee",
            "reseller-bonus",
            "fixed-costs",
            "giveaway-wallet",
            "prepaid-card-fee",
            "e-money-licence-capital",
            "small-token-issuer",
            "paid-by-card",
            "significant-token-of-a-bank",
            "outside-custody",
            "emt-recovery-plan",
            "emt-white-paper-loss",
            "custody-anywhere");
  }
}
