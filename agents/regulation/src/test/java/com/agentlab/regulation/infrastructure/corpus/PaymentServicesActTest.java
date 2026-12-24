package com.agentlab.regulation.infrastructure.corpus;

import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.domain.corpus.ProvisionPart;
import com.agentlab.regulation.domain.corpus.ProvisionText;
import com.agentlab.regulation.test.fixtures.JapaneseActFixtures;
import com.agentlab.regulation.test.fixtures.ProvisionTextFixtures;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PaymentServicesActTest {

  private static final Path FILE = Path.of("corpus/payment-services-act-2023-06-01.docx");

  private static Act law;
  private static Map<String, Provision> provisions;

  @BeforeAll
  static void read() {
    law = CorpusFolders.reading(Path.of("corpus")).read().getLast();
    provisions =
        law.provisions().stream()
            .collect(toMap(provision -> provision.address().toString(), provision -> provision));
  }

  @Test
  void shouldNameItsSourceItsLicenceAndTheAmendmentsItLacks() {
    // when
    var details = law.details();

    // then
    assertThat(details)
        .returns("psa", ActDetails::key)
        .returns(
            URI.create("https://www.japaneselawtranslation.go.jp/en/laws/view/4477/en"),
            ActDetails::origin)
        .returns(
            List.of(
                "Act No. 68 of 2022",
                "Act No. 97 of 2022",
                "Act No. 79 of 2023",
                "Act No. 66 of 2025",
                "Act No. 64 of 2026"),
            ActDetails::missingAmendments);
    assertThat(details.licence())
        .contains("Ministry of Justice", "Public Data License (Version 1.0)", "edited");
  }

  @ParameterizedTest
  @CsvSource({"ARTICLE,202", "PARAGRAPH,441", "POINT,488"})
  void shouldHoldEveryLevelOfTheJapaneseText(ProvisionKind kind, int count) {
    // when
    var ofKind = provisions.values().stream().filter(provision -> provision.kind() == kind);

    // then
    assertThat(ofKind).hasSize(count);
  }

  @Test
  void shouldHoldEverySubItemOfTheJapaneseText() {
    // when
    var subItems =
        provisions.keySet().stream()
            .filter(address -> address.matches("psa:[^(]+\\([^)]+\\)\\([^)]+\\)\\([^)]+\\)"));

    // then
    assertThat(subItems).hasSize(44);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "psa:62-3|No person may provide electronic payment instruments services unless the person is"
            + " registered by the Prime Minister.",
        "psa:62-3(1)|No person may provide electronic payment instruments services unless the person"
            + " is registered by the Prime Minister.",
        "psa:4(1)(i)|passenger tickets, admission tickets, and those similar thereto specified by"
            + " Cabinet Order;",
        "psa:63-9-2(1)(iii)|the fact that cryptoassets are not the Japanese currency or a foreign"
            + " currency; and",
        "psa:2(5)(iii)|specified beneficial interest in a trust; and",
        "psa:118(1)(ii)|a person who, in violation of the provisions of Article 89, paragraph (2),"
            + " uses certain wording in its name which is likely to mislead the public into believing"
            + " that the person is a certified association for payment service providers.",
      })
  void shouldHoldAProvisionWordForWord(String address, String text) {
    // when
    var provision = provisions.get(address);

    // then
    assertThat(provision).returns(text, Provision::text);
  }

  @ParameterizedTest
  @CsvSource({
    "psa:62-3,Registration of Electronic Payment Instruments Service Providers",
    "psa:2-2,General Provisions",
    "psa:118,Penal Provisions"
  })
  void shouldNameAnArticleByItsCaptionOrItsChapter(String address, String title) {
    // when
    var provision = provisions.get(address);

    // then
    assertThat(provision.articleTitle()).isEqualTo(title);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = ';',
      value = {
        "psa:37-2(2);34;| Article 2, paragraph (25) | funds transfer business | specified funds"
            + " transfer business |",
        "psa:62-8(2);16;| Article 62-5, paragraph (2) | applicant | person who made a notification under the provisions of"
            + " Article 62-8, paragraph (3) |",
        "psa:62-17(2);6;| Article 37-3, paragraph (1), item (v) | money rate, the value of currencies, quotations on the financial"
            + " instruments market | value of currencies |",
        "psa:101(1);4;| Customers | Users |",
        "psa:101(2);15;| Article 52-67, paragraph (3) | banking service provider | funds transfer"
            + " service provider, etc. |",
      })
  void shouldKeepEachTableWholeInItsParagraph(String address, int rows, String row) {
    // when
    var lines = provisions.get(address).ownText().lines().filter(line -> line.startsWith("|"));

    // then
    assertThat(lines).hasSize(rows).contains(row);
  }

  @Test
  void shouldHoldEveryWordOfTheFileFromItsFirstArticleOn() {
    // given
    var headings = Set.of("en3", "enf2", "ena", "jaen");
    var written =
        JapaneseActFixtures.rawParagraphs(FILE).stream()
            .dropWhile(paragraph -> !paragraph.style().equals("enf3"))
            .filter(paragraph -> !headings.contains(paragraph.style()))
            .map(paragraph -> paragraph.text().replaceFirst("^Article \\S+  ", ""))
            .filter(text -> !text.isBlank())
            .toList();

    // when
    var held =
        law.provisions().stream()
            .filter(provision -> provision.kind() == ProvisionKind.ARTICLE)
            .flatMap(article -> article.text().lines())
            .filter(line -> !line.startsWith("|"));

    // then
    assertThat(held).containsExactlyElementsOf(written);
  }

  @Test
  void shouldHoldEveryCellOfTheFilesTables() {
    // given
    var written =
        JapaneseActFixtures.rawParagraphs(FILE).stream()
            .filter(paragraph -> paragraph.style().equals("jaen") && !paragraph.text().isBlank())
            .map(paragraph -> paragraph.text().strip())
            .toList();

    // when
    var held =
        provisions.values().stream()
            .flatMap(provision -> provision.ownText().lines())
            .filter(line -> line.startsWith("|"))
            .flatMap(row -> Stream.of(row.split("\\|")))
            .map(String::strip)
            .collect(toSet());

    // then
    assertThat(written).hasSize(227).allMatch(held::contains);
  }

  @Test
  void shouldShowEveryArticleInPartsTheModelCanRead() {
    // given
    var articles =
        law.provisions().stream().filter(provision -> provision.kind() == ProvisionKind.ARTICLE);

    // when
    var parts =
        articles
            .map(article ->
                law.provisions().stream()
                    .filter(provision ->
                        provision.equals(article)
                            || provision.address().toString().startsWith(article.address() + "("))
                    .map(ProvisionTextFixtures::held)
                    .toList())
            .flatMap(withAllBelow -> ProvisionText.of(withAllBelow).parts(4_000).stream())
            .toList();

    // then
    assertThat(parts)
        .hasSizeGreaterThan(202)
        .extracting(ProvisionPart::text)
        .allMatch(text -> text.length() <= 4_000);
  }

  @Test
  void shouldHaveItsChaptersAndSectionsAsDivisions() {
    // when
    var divisions = law.structure().divisions();

    // then
    assertThat(divisions)
        .hasSize(37)
        .filteredOn(division -> division.name().equals("Chapter III-2, Section 1"))
        .singleElement()
        .returns("General Provisions", Division::heading);
  }
}
