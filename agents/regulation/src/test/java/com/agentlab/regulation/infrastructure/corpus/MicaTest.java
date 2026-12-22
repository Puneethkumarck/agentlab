package com.agentlab.regulation.infrastructure.corpus;

import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionKind;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class MicaTest {

  private static Map<String, Provision> provisions;

  @BeforeAll
  static void parse() throws IOException {
    provisions =
        new EuActParser()
            .parse("mica", Files.readString(Path.of("corpus/mica-2024-01-09.xhtml"))).stream()
                .collect(
                    toMap(provision -> provision.address().toString(), provision -> provision));
  }

  @ParameterizedTest
  @CsvSource({"ARTICLE,150", "PARAGRAPH,738", "POINT,950"})
  void shouldReadEveryArticleParagraphAndPoint(ProvisionKind kind, int count) {
    // when
    var ofKind = provisions.values().stream().filter(provision -> provision.kind() == kind);

    // then
    assertThat(ofKind).hasSize(count);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "mica:36(1)(a)|the risks associated to the assets referenced by the asset-referenced tokens are"
            + " covered; and",
        "mica:3(1)(7)|‘electronic money token’ or ‘e-money token’ means a type of crypto-asset that"
            + " purports to maintain a stable value by referencing the value of one official currency;",
        "mica:50(1)|Notwithstanding Article 12 of Directive 2009/110/EC, issuers of e-money tokens shall"
            + " not grant interest in relation to e-money tokens.",
        "mica:2(4)(b)|deposits, including structured deposits;",
        "mica:142(2)(b)|an assessment of the necessity and feasibility of regulating lending and borrowing"
            + " of crypto-assets;",
        "mica:54(a)|at least 30 % of the funds received is always deposited in separate accounts in"
            + " credit institutions;",
      })
  void shouldHoldAProvisionWordForWord(String address, String text) {
    // when
    var provision = provisions.get(address);

    // then
    assertThat(provision).returns(text, Provision::text);
  }

  @Test
  void shouldHoldAParagraphWithItsUnnumberedTextAndPoints() {
    // when
    var provision = provisions.get("mica:36(1)");

    // then
    assertThat(provision)
        .returns(
            "Obligation to have a reserve of assets, and composition and management of such reserve of"
                + " assets",
            Provision::articleTitle)
        .returns(
            """
            Issuers of asset-referenced tokens shall constitute and at all times maintain a reserve of assets.
            The reserve of assets shall be composed and managed in such a way that:
            (a) the risks associated to the assets referenced by the asset-referenced tokens are covered; and
            (b) the liquidity risks associated to the permanent rights of redemption of the holders are addressed.\
            """,
            Provision::text);
  }

  @Test
  void shouldHoldAnArticleWithoutNumberedParagraphs() {
    // when
    var provision = provisions.get("mica:54");

    // then
    assertThat(provision)
        .returns(
            """
            Funds received by issuers of e-money tokens in exchange for e-money tokens and safeguarded in accordance with Article 7(1) of Directive 2009/110/EC shall comply with the following:
            (a) at least 30 % of the funds received is always deposited in separate accounts in credit institutions;
            (b) the remaining funds received are invested in secure, low-risk assets that qualify as highly liquid financial instruments with minimal market risk, credit risk and concentration risk, in accordance with Article 38(1) of this Regulation, and are denominated in the same official currency as the one referenced by the e-money token.\
            """,
            Provision::text);
  }

  @Test
  void shouldHoldDashItemsInTheirNestedPoint() {
    // when
    var provision = provisions.get("mica:17(1)(b)(ii)");

    // then
    assertThat(provision.text())
        .isEqualTo(
            """
            a legal opinion that the asset-referenced token does not qualify as either of the following:
            — a crypto-asset excluded from the scope of this Regulation pursuant to Article 2(4);
            — an e-money token;\
            """);
  }

  @ParameterizedTest
  @ValueSource(strings = {"mica:146", "mica:147"})
  void shouldHoldAnAmendmentOfAnotherLawAsOneArticle(String article) {
    // when
    var addresses = provisions.keySet().stream().filter(address -> address.startsWith(article));

    // then
    assertThat(addresses).containsExactly(article);
  }

  @Test
  void shouldHoldNoFootnoteOrVersionMarksNorStraySpaces() {
    // when
    var texts = provisions.values().stream().map(Provision::text);

    // then
    assertThat(texts).noneMatch(text -> text.matches("(?s).*([►◄▼]|\\( |\\(\\)|\\(\\*| [,;.)]).*"));
  }

  @Test
  void shouldHoldNoEmptyProvision() {
    // when
    var texts = provisions.values().stream().map(Provision::text);

    // then
    assertThat(texts).noneMatch(String::isBlank);
  }
}
