package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.shopAct;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.term;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class DefinedTermsTest {

  @Test
  void shouldReadEveryFormOfADefinedTerm() {
    // given
    var act =
        shopAct(
            Map.of(
                "2(1)", "‘paper lantern’, ‘lantern’ or ‘PL’ means a lamp;",
                "2(2)", "‘keeper’s stock’ means the lamps of a keeper.",
                "4(1)", "A lamp called ‘bright’ means nothing here.",
                "4(2)", "‘Bright’ lamps are sold."));

    // when
    var terms = DefinedTerms.in(act.provisions());

    // then
    assertThat(terms)
        .containsExactly(
            term("paper lantern", "shop:2(1)"),
            term("lantern", "shop:2(1)"),
            term("PL", "shop:2(1)"),
            term("keeper’s stock", "shop:2(2)"));
  }
}
