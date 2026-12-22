package com.agentlab.regulation.domain.answer;

import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.OTHER_LAW;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.duties;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionText;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class GivenProvisionsTest {

  private static final int WHOLE = 4_000;
  private static final int IN_PARTS = 59;

  private final GivenProvisions given = new GivenProvisions();

  @ParameterizedTest
  @ValueSource(
      strings = {"lantern:3(1)", "lantern:3(1)(a)", "lantern:3(1)(b)", "lantern:3(1)(b)(i)"})
  void shouldCountAProvisionAndAllThatIsInItOnceItWasGivenWhole(String address) {
    // given
    given.add(duties(), duties().parts(WHOLE).getFirst(), 1);

    // when
    var inFull = given.inFullBefore(2, ProvisionAddress.parse(address));

    // then
    assertThat(inFull).isPresent();
  }

  @Test
  void shouldNotCountAProvisionGivenInTheStepOfTheAnswer() {
    // given
    given.add(duties(), duties().parts(WHOLE).getFirst(), 2);

    // when
    var inFull = given.inFullBefore(2, duties().provision().address());

    // then
    assertThat(inFull).isEmpty();
  }

  @ParameterizedTest
  @CsvSource({
    "lantern:3(1)(a),true",
    "lantern:3(1)(b)(i),false",
    "lantern:3(1)(b),false",
    "lantern:3(1),false",
    "lantern:99,false"
  })
  void shouldCountOnlyWhatIsWhollyInThePartsGiven(String address, boolean expected) {
    // given
    given.add(duties(), duties().parts(IN_PARTS).get(1), 1);

    // when
    var inFull = given.inFullBefore(2, ProvisionAddress.parse(address));

    // then
    assertThat(inFull.isPresent()).isEqualTo(expected);
  }

  @Test
  void shouldCountAProvisionOfWhichEveryPartWasGiven() {
    // given
    duties().parts(IN_PARTS).forEach(part -> given.add(duties(), part, 1));

    // when
    var inFull = given.inFullBefore(2, duties().provision().address());

    // then
    assertThat(inFull).contains(duties().provision());
  }

  @Test
  void shouldKeepTheFirstStepWhenAProvisionIsGivenAgain() {
    // given
    var part = duties().parts(WHOLE).getFirst();
    given.add(duties(), part, 1);
    given.add(duties(), part, 2);

    // when
    var inFull = given.inFullBefore(2, duties().provision().address());

    // then
    assertThat(inFull).isPresent();
  }

  @ParameterizedTest
  @CsvSource({
    "Regulation (EU) 2023/1114,true",
    "MiCA (2023/1114),true",
    "a regulation (eu),true",
    "Directive (EU) 2015/2366,false",
    "Regulation (EU) 2023/11,false",
    "the Bell Act,false"
  })
  void shouldKnowWhichActsTheShownTextsName(String act, boolean expected) {
    // given
    var text = ProvisionText.of(List.of(OTHER_LAW));
    given.add(text, text.parts(WHOLE).getFirst(), 1);
    given.addShown("What a  Regulation\n(EU) is.");

    // when
    var named = given.names(act);

    // then
    assertThat(named).isEqualTo(expected);
  }
}
