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
        "May it be used in the euro area?",
        "Does the European Union allow it?",
        "What must a Member State do?",
        "Is it legal under U.S. law?",
        "Who may issue it in Dubai?",
        "What does the Payment Services Act say?",
        "What happens in each member state?",
        "What does EBA decide?",
        "What licence is needed in Singapore?"
      })
  void shouldSeeTheNameOfACountryAUnionAnAuthorityOrAnAct(String question) {
    // when
    var names = NamedJurisdiction.in(question);

    // then
    assertThat(names).isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "May a neutral keeper use us as a museum?",
        "What about a dollar stablecoin?",
        "How many euros does it need?",
        "May the issuer of a coin pegged to the US dollar pay interest?",
        "Is a coin backed by US Treasury bills safe?",
        "May it hold my yen?"
      })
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
            "custodian-capital",
            "bank-own-funds",
            "outside-custody",
            "emt-recovery-plan",
            "emt-white-paper-loss",
            "custody-anywhere");
  }

  @Test
  void shouldFindTheTermOfOneJurisdiction() {
    // when
    var term = NamedJurisdiction.term("May the issuer of an e-money token charge a fee?");

    // then
    assertThat(term).contains("e-money");
  }

  @Test
  void shouldFindNoTermInEverydayWords() {
    // when
    var term = NamedJurisdiction.term("My crypto custodian lost my coins. What does it owe me?");

    // then
    assertThat(term).isEmpty();
  }
}
