package com.agentlab.regulation.domain.answer;

import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.OTHER_LAW;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.duties;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;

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
  @CsvSource(
      delimiter = '|',
      value = {
        "Regulation (EU) 2023/1114|Regulation (EU) 2023/1114",
        "MiCA (2023/1114), which I would like to say a lot more about|Regulation (EU) 2023/1114",
        "Regulation (EU) No 575/2013|Regulation (EU) No 575/2013",
        "Directive 2014/65/EU|2014/65/EU",
        "the securities act of 1933|the Securities Act of 1933"
      })
  void shouldNameAnOutsideActAsTheLawWritesIt(String act, String expected) {
    // given
    given.addShown(OTHER_LAW.text());
    given.addShown("Directives 2013/36/EU and\n2014/65/EU and Regulation (EU) No 575/2013 apply.");
    given.addShown("As defined in the  Securities Act of 1933.");

    // when
    var named = given.outsideAct(act);

    // then
    assertThat(named).contains(expected);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Directive (EU) 2015/2366",
        "Regulation (EU) 2023/11",
        "Regulation (EU) 2023/1114 and Directive (EU) 2015/2366",
        "the Bell Act",
        "Act",
        "a",
        "a keeper",
        "this Regulation",
        "securities act of 1933 and more"
      })
  void shouldNotNameAnActThatNoShownTextNames(String act) {
    // given
    given.addShown(OTHER_LAW.text());
    given.addShown("Under this Regulation a keeper follows the Securities Act of 1933.");

    // when
    var named = given.outsideAct(act);

    // then
    assertThat(named).isEmpty();
  }

  @Test
  void shouldKnowAfterAStopWhatWasGivenBefore() {
    // given
    given.add(duties(), duties().parts(IN_PARTS).get(1), 1);
    given.addShown(OTHER_LAW.text());

    // when
    var after = GivenProvisions.goOn(given.soFar(), address -> duties());

    // then
    assertThat(after.inFullBefore(2, ProvisionAddress.parse("lantern:3(1)(a)"))).isPresent();
    assertThat(after.inFullBefore(1, ProvisionAddress.parse("lantern:3(1)(a)"))).isEmpty();
    assertThat(after.inFullBefore(2, ProvisionAddress.parse("lantern:3(1)"))).isEmpty();
    assertThat(after.outsideAct("Regulation (EU) 2023/1114")).contains("Regulation (EU) 2023/1114");
    assertThat(after.soFar()).isEqualTo(given.soFar());
  }
}
