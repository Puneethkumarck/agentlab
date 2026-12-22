package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.outsideAnyReference;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.writtenFrom;
import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.DefinedTerm;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionKind;

import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GeniusActTest {

  private static Act law;
  private static Map<String, Provision> provisions;

  @BeforeAll
  static void read() {
    law = CorpusFolders.reading(Path.of("corpus")).read().getLast();
    provisions =
        law.provisions().stream()
            .collect(toMap(provision -> provision.address().toString(), provision -> provision));
  }

  @ParameterizedTest
  @CsvSource({
    "SECTION,20",
    "SUBSECTION,80",
    "PARAGRAPH,201",
    "SUBPARAGRAPH,221",
    "CLAUSE,115",
    "SUBCLAUSE,41",
    "ITEM,6",
    "ARTICLE,0",
    "POINT,0"
  })
  void shouldHoldEveryNumberedLevelOfTheFile(ProvisionKind kind, int count) {
    // when
    var ofKind = provisions.values().stream().filter(provision -> provision.kind() == kind);

    // then
    assertThat(ofKind).hasSize(count);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "genius:4(a)(1)(A)(iii)(I)|with a remaining maturity of 93 days or less; or",
        "genius:2(6)|Digital asset.—The term “digital asset” means any digital representation of"
            + " value that is recorded on a cryptographically secured distributed ledger.",
        "genius:2(22)(B)(i)|is a national currency;",
        "genius:18(c)(1)(B)|Registration approval.—A registration of a foreign payment stablecoin"
            + " issuer filed in accordance with this section shall be deemed approved on the date that"
            + " is 30 days after the date the Comptroller receives the registration, unless the"
            + " Comptroller notifies the foreign payment stablecoin issuer in writing that such"
            + " registration has been rejected.",
      })
  void shouldHoldAProvisionWordForWord(String address, String text) {
    // when
    var provision = provisions.get(address);

    // then
    assertThat(provision).returns(text, Provision::text);
  }

  @Test
  void shouldHoldASectionWithItsParagraphsUnderItsHeading() {
    // when
    var section = provisions.get("genius:20");

    // then
    assertThat(section)
        .returns("EFFECTIVE DATE", Provision::articleTitle)
        .returns(
            """
            This Act, and the amendments made by this Act, shall take effect on the earlier of
            (1) the date that is 18 months after the date of enactment of this Act; or
            (2) the date that is 120 days after the date on which the primary Federal payment stablecoin regulators issue any final regulations implementing this Act.\
            """,
            Provision::text);
  }

  @Test
  void shouldKeepWhatAnAmendmentQuotesInTheAmendment() {
    // when
    var amendment = provisions.get("genius:11(b)");

    // then
    assertThat(amendment.text())
        .endsWith(
            "after paragraph (40B) the following:\n“(40C) The terms ‘payment stablecoin’ and"
                + " ‘permitted payment stablecoin issuer’ have the meanings given those terms in"
                + " section 2 of the GENIUS Act.”.");
    assertThat(provisions.keySet()).noneMatch(address -> address.contains("(40C)"));
  }

  @Test
  void shouldHoldNoPageMarksOrMarginNotes() {
    // when
    var texts = provisions.values().stream().map(Provision::text);

    // then
    assertThat(texts)
        .noneMatch(
            text -> Pattern.compile("139 STAT|USC \\d|Time period\\.|\u00ad").matcher(text).find());
  }

  @Test
  void shouldDefineATermInEachDefinitionOfSection2() {
    // when
    var defining =
        law.structure().terms().stream()
            .map(term -> term.definition().toString())
            .filter(address -> address.startsWith("genius:2("))
            .distinct();

    // then
    assertThat(defining).hasSize(33);
    assertThat(law.structure().terms())
        .extracting(DefinedTerm::term)
        .contains("payment stablecoin", "permitted payment stablecoin issuer", "home State")
        .hasSize(39)
        .doesNotContain("security", "commodity", "State depository institution");
    assertThat(law.structure().terms())
        .filteredOn(term -> "digital asset service provider".equals(term.term()))
        .extracting(term -> term.definition().toString())
        .containsExactly("genius:2(7)");
  }

  @Test
  void shouldMissNoProvisionNamedByItsLabel() {
    // given
    var named = Pattern.compile("(?i)\\b(?:sub)?(?:section|paragraph|clause)s? (?:\\d|\\()");

    // when
    var missed = outsideAnyReference(law, named);

    // then
    assertThat(missed).isEmpty();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "2(1)|Federal Deposit Insurance Act: section 3 (12 U.S.C. 1813)",
        "2(2)(B)|Public Law 91–508: chapter 2 of title I (12 U.S.C. 1951 et seq.)",
        "2(2)(C)|United States Code: subchapter II of chapter 53 of title 31",
        "4(a)(2)(A)|4(a)(1)(A)(iv);4(a)(1)(A)(v)",
        "4(a)(7)(A)(v)|4(a)(7)(A)(i);4(a)(7)(A)(ii);4(a)(7)(A)(iii);4(a)(7)(A)(iv)",
        "4(a)(12)(A)(i)(II)|2(7)(A);2(7)(B);4(a)(7)(A)",
        "8(c)(1)|8(b)(1)(B)",
        "4(i)(2)|United States Code: section 208 of title 18;"
            + "Code of Federal Regulations: sections 2635.702 and 2635.802 of title 5;"
            + "United States Code: section 202 of title 18;"
            + "not understood: section 208 of that title",
        "9(c)|Countering America’s Adversaries Through Sanctions Act:"
            + " sections 261 and 262 (Public Law 115–44; 131 Stat. 934)",
        "17(b)|Investment Company Act of 1940: 15 U.S.C. 80a–1 et seq.",
        "17(b)(1)|Investment Company Act of 1940: section 2(a)(36) (15 U.S.C. 80a–2(a)(36));2",
        "17(a)|Investment Advisers Act of 1940: section 202(a)(18) (15 U.S.C. 80b–2(a)(18));2",
        "11(d)(1)|not understood: subsection (a);not understood: paragraph (1);"
            + "not understood: subsection (e)",
      })
  void shouldLeadWhereTheLawSays(String from, String targets) {
    // when
    var references = writtenFrom(law, from);

    // then
    assertThat(references).containsExactly(targets.split(";(?! )"));
  }
}
