package com.agentlab.regulation.domain.corpus;

import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.DATE;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.DUTIES;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.NAME;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.RECORD;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.TEST;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.duties;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.heldProvision;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import java.util.List;

import org.junit.jupiter.api.Test;

class ProvisionTextTest {

  @Test
  void shouldBeOnePartWhenItFits() {
    // given
    var text = duties();

    // when
    var parts = text.parts(DUTIES.text().length());

    // then
    assertThat(parts).hasSize(1);
    assertThat(parts.getFirst())
        .returns(DUTIES.text(), ProvisionPart::text)
        .returns(List.of(DUTIES.address()), ProvisionPart::holds);
  }

  @Test
  void shouldFillEachPartWithWholeProvisionsWhileTheyFit() {
    // given
    var text = duties();

    // when
    var parts = text.parts(110);

    // then
    assertThat(parts)
        .extracting(ProvisionPart::text)
        .containsExactly(
            "A keeper shall:\n(a) test each paper lantern before its sale;",
            "(b) keep a record that shows:\n(i) the date of the test; and\n(ii) the name of the person who"
                + " tested it.",
            "The record is kept for a year.");
    assertThat(parts)
        .extracting(ProvisionPart::holds)
        .containsExactly(List.of(TEST.address()), List.of(RECORD.address()), List.of());
  }

  @Test
  void shouldOpenAProvisionThatDoesNotFitIntoOnePart() {
    // given
    var text = duties();

    // when
    var parts = text.parts(59);

    // then
    assertThat(parts)
        .extracting(ProvisionPart::text)
        .containsExactly(
            "A keeper shall:",
            "(a) test each paper lantern before its sale;",
            "(b) keep a record that shows:\n(i) the date of the test; and",
            "(ii) the name of the person who tested it.",
            "The record is kept for a year.");
    assertThat(parts)
        .extracting(ProvisionPart::holds)
        .containsExactly(
            List.of(),
            List.of(TEST.address()),
            List.of(DATE.address()),
            List.of(NAME.address()),
            List.of());
  }

  @Test
  void shouldFindAParagraphThatShowsNoNumber() {
    // given
    var article =
        heldProvision("lantern:1", "A keeper shall:\n(i) light it; and\n(ii) dim it.", "");
    var paragraph = heldProvision("lantern:1(1)", article.text(), "A keeper shall:");
    var light = heldProvision("lantern:1(1)(i)", "light it; and");
    var dim = heldProvision("lantern:1(1)(ii)", "dim it.");

    // when
    var parts = ProvisionText.of(List.of(article, paragraph, light, dim)).parts(35);

    // then
    assertThat(parts)
        .extracting(ProvisionPart::text)
        .containsExactly("A keeper shall:\n(i) light it; and", "(ii) dim it.");
  }

  @Test
  void shouldNotTakeALineOfItsOwnForAChildWithTheSameWords() {
    // given
    var paragraph = heldProvision("lantern:1(1)", "light it\n(a) light it", "light it");
    var point = heldProvision("lantern:1(1)(a)", "light it");

    // when
    var parts = ProvisionText.of(List.of(paragraph, point)).parts(12);

    // then
    assertThat(parts)
        .extracting(ProvisionPart::text, ProvisionPart::holds)
        .containsExactly(
            tuple("light it", List.of()), tuple("(a) light it", List.of(point.address())));
  }

  @Test
  void shouldNeverCutAPieceThatIsLongerThanThePart() {
    // given
    var text = duties();

    // when
    var parts = text.parts(1);

    // then
    assertThat(parts)
        .extracting(ProvisionPart::text)
        .contains("(a) test each paper lantern before its sale;");
  }

  @Test
  void shouldFindAProvisionBelowAlsoWhenItsWordsStandEarlier() {
    // given
    var paragraph =
        heldProvision("lamps:1(1)", "Each lamp shall be: safe\n(a) safe\n(b) safe", "safe");
    var first = heldProvision("lamps:1(1)(a)", "safe");
    var second = heldProvision("lamps:1(1)(b)", "safe");

    // when
    var parts = ProvisionText.of(List.of(paragraph, first, second)).parts(10);

    // then
    assertThat(parts)
        .extracting(ProvisionPart::holds)
        .containsExactly(List.of(), List.of(first.address()), List.of(second.address()));
  }

  @Test
  void shouldRefuseAProvisionBelowWhoseTextIsNotInIt() {
    // given
    var paragraph = heldProvision("lamps:1(1)", "Each lamp shall be safe.");
    var point = heldProvision("lamps:1(1)(a)", "bright");

    // when
    var thrown = catchThrowable(() -> ProvisionText.of(List.of(paragraph, point)));

    // then
    assertThat(thrown)
        .isInstanceOf(ActMalformedException.class)
        .hasMessageContaining("lamps:1(1)(a)");
  }
}
