package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.outsideAnyReference;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.writtenFrom;
import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.application.config.CorpusProperties;
import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionKind;

import java.net.URI;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;

class EMoneyDirectiveTest {

  private static final Pattern NUMBERED_ARTICLE = Pattern.compile("\\bArticles? \\d");

  private static List<Act> acts;
  private static Act directive;
  private static Map<String, Provision> provisions;

  @BeforeAll
  static void read() {
    acts =
        new CorpusFolderAdapter(
                new CorpusProperties(Path.of("corpus")),
                new EuActParser(),
                new EuDivisionParser(),
                Mappers.getMapper(ManifestMapper.class))
            .read();
    directive = acts.getLast();
    provisions =
        directive.provisions().stream()
            .collect(toMap(provision -> provision.address().toString(), provision -> provision));
  }

  @Test
  void shouldBeTheSecondActInItsConsolidatedVersion() {
    // when
    var details = directive.details();

    // then
    assertThat(details)
        .returns("emd", ActDetails::key)
        .returns("02009L0110-20180113", ActDetails::identifier)
        .returns(
            URI.create("http://publications.europa.eu/resource/celex/02009L0110-20180113"),
            ActDetails::origin)
        .returns(LocalDate.of(2018, 1, 13), ActDetails::version);
  }

  @ParameterizedTest
  @CsvSource({"ARTICLE,24", "PARAGRAPH,56", "POINT,31"})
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
        "emd:2(1)|‘electronic money institution’ means a legal person that has been granted"
            + " authorisation under Title II to issue electronic money;",
        "emd:3(1)|Without prejudice to this Directive, Article 5, Articles 11 to 17, Article 19(5) and"
            + " (6) and Articles 20 to 31 of Directive (EU) 2015/2366 of the European Parliament and of"
            + " the Council, including the delegated acts adopted under Article 15(4), Article 28(5) and"
            + " Article 29(7) thereof, shall apply to electronic money institutions mutatis mutandis.",
        "emd:4|Member States shall require electronic money institutions to hold, at the time of"
            + " authorisation, initial capital, comprised of the items set out in Article 57(a) and (b)"
            + " of Directive 2006/48/EC, of not less than EUR 350 000.",
        "emd:11(4)(c)|where redemption is requested more than one year after the date of termination of"
            + " the contract.",
        "emd:24|This Directive is addressed to the Member States.",
      })
  void shouldHoldAProvisionWordForWord(String address, String text) {
    // when
    var provision = provisions.get(address);

    // then
    assertThat(provision).returns(text, Provision::text);
  }

  @Test
  void shouldKeepWhatAnAmendmentQuotesInTheAmendment() {
    // when
    var provision = provisions.get("emd:20(1)(a)");

    // then
    assertThat(provision)
        .returns(
            """
            point 1 is replaced by the following:
            ‘1. “credit institution” means an undertaking the business of which is to receive deposits or other repayable funds from the public and to grant credits for its own account;’\
            """,
            Provision::text);
    assertThat(provisions).doesNotContainKeys("emd:20(1)(a)(1)", "emd:20(15)");
  }

  @Test
  void shouldHoldNoMarksOfTheConsolidation() {
    // when
    var texts = provisions.values().stream().map(Provision::text);

    // then
    assertThat(texts).noneMatch(text -> Pattern.compile("[►◄▼]").matcher(text).find());
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "1(2)|Title II",
        "2(3)|1(1);1(3);9",
        "3(1)|Directive (EU) 2015/2366: Article 5;Directive (EU) 2015/2366: Articles 11 to 17;"
            + "Directive (EU) 2015/2366: Article 19(5) and (6);"
            + "Directive (EU) 2015/2366: Articles 20 to 31;Directive (EU) 2015/2366: Article 15(4);"
            + "Directive (EU) 2015/2366: Article 28(5);Directive (EU) 2015/2366: Article 29(7)",
        "6(4)|Directive 2007/64/EC: Article 16(2) and (4);6(1)(a)",
        "9(1)|3;4;5;7;Directive 2007/64/EC: Articles 20, 22, 23 and 24;6(1)(a);6(1)(b);6(1)(c);"
            + "6(1)(d);6(1)(e);9(1)(a);Directive 2007/64/EC: Article 26",
        "15(2)|Decision 1999/468/EC: Article 5a(1) to (4);Decision 1999/468/EC: Article 7;"
            + "Decision 1999/468/EC: Article 8",
        "16(1)|1(3);3(3);5(7);7(4);9;18(2)",
        "19(2)|not understood: Article 11(5), point (d);2(2);11",
        "20(1)(b)|not understood: point 5;not understood: points 2 to 12 and 15 of Annex I",
      })
  void shouldLeadWhereTheLawSays(String from, String targets) {
    // when
    var references = writtenFrom(directive, from);

    // then
    assertThat(references).containsExactly(targets.split(";"));
  }

  @Test
  void shouldFindEveryArticleNamedByItsNumber() {
    // when
    var missed = outsideAnyReference(directive, NUMBERED_ARTICLE);

    // then
    assertThat(missed).isEmpty();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "electronic money|mica:3(1)(44);emd:2(2)",
        "electronic money institution|mica:3(1)(43);emd:2(1)",
        "average outstanding electronic money|emd:2(4)",
      })
  void shouldDefineATermInEachActThatDefinesIt(String term, String definitions) {
    // when
    var defined =
        acts.stream()
            .flatMap(act -> act.structure().terms().stream())
            .filter(known -> known.term().equals(term))
            .map(known -> known.definition().toString());

    // then
    assertThat(defined).containsExactly(definitions.split(";"));
  }
}
