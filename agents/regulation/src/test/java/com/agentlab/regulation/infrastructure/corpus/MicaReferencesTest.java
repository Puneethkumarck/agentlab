package com.agentlab.regulation.infrastructure.corpus;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.application.config.CorpusProperties;
import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.DefinedTerm;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.test.fixtures.ReferenceFixtures;

import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;

class MicaReferencesTest {

  private static final Pattern NUMBERED_ARTICLE = Pattern.compile("\\bArticles? \\d");

  private static Act mica;

  @BeforeAll
  static void read() {
    mica =
        new CorpusFolderAdapter(
                new CorpusProperties(Path.of("corpus")),
                new EuActParser(),
                new EuDivisionParser(),
                Mappers.getMapper(ManifestMapper.class))
            .read()
            .getFirst();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "17(4)|35",
        "58(3)|22;23;24(3)",
        "49(6)|46",
        "48(1)|50;53",
        "35(1)|67(3)",
        "4(5)|4(3)",
        "56(1)|43(1)",
        "55|Title III, Chapter 6;46(2);47(3)",
        "54|Directive 2009/110/EC: Article 7(1)",
        "54(b)|38(1)",
        "35(2)|Regulation (EU) No 575/2013: Articles 26 to 30;Regulation (EU) No 575/2013: Article 36;"
            + "Regulation (EU) No 575/2013: Article 46(4);Regulation (EU) No 575/2013: Article 48",
        "50(1)|Directive 2009/110/EC: Article 12",
      })
  void shouldLeadWhereTheLawSays(String from, String targets) {
    // when
    var references = from(from);

    // then
    assertThat(references).contains(targets.split(";"));
  }

  @Test
  void shouldNotTakeAnotherActsArticlesForItsOwn() {
    // when
    var references = from("35(2)");

    // then
    assertThat(references).doesNotContain("36", "46", "46(4)", "48");
  }

  @Test
  void shouldNotTakeTheSupervisorsArticle16ForItsOwn() {
    // when
    var toArticle16 =
        mica.structure().references().stream()
            .filter(reference -> written(reference).equals("16"))
            .map(Reference::from)
            .map(from -> provision(from.toString()).ownText());

    // then
    assertThat(toArticle16)
        .noneMatch(text -> text.contains("Article 16 of Regulation"));
  }

  @Test
  void shouldFindEveryArticleNamedByItsNumber() {
    // when
    var missed =
        mica.provisions().stream()
            .flatMap(provision ->
                NUMBERED_ARTICLE
                    .matcher(provision.ownText())
                    .results()
                    .filter(named -> !isInsideAReference(provision, named.start()))
                    .map(named -> provision.address() + " at " + named.start()));

    // then
    assertThat(missed).isEmpty();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "distributed ledger technology|mica:3(1)(1)",
        "DLT|mica:3(1)(1)",
        "electronic money token|mica:3(1)(7)",
        "e-money token|mica:3(1)(7)",
      })
  void shouldLeadFromATermToItsDefinition(String term, String definition) {
    // when
    var terms = mica.structure().terms();

    // then
    assertThat(terms)
        .filteredOn(defined -> defined.term().equals(term))
        .extracting(defined -> defined.definition().toString())
        .containsExactly(definition);
  }

  @Test
  void shouldDefineATermInEachOfThe51Definitions() {
    // when
    var definitions =
        mica.structure().terms().stream().map(DefinedTerm::definition).distinct().toList();

    // then
    assertThat(definitions)
        .hasSize(51)
        .allMatch(address -> address.toString().startsWith("mica:3(1)("));
    assertThat(mica.structure().terms()).hasSize(53);
  }

  @Test
  void shouldHoldEveryArticleInOneTitle() {
    // when
    var titles =
        mica.structure().divisions().stream()
            .filter(division -> !division.name().contains("Chapter"))
            .toList();

    // then
    assertThat(titles).hasSize(9);
    assertThat(titles.stream().flatMap(title -> title.articles().stream()))
        .hasSize(150)
        .doesNotHaveDuplicates();
    assertThat(mica.structure().divisions()).hasSize(27);
  }

  private static List<String> from(String place) {
    return mica.structure().references().stream()
        .filter(reference -> reference.from().toString().equals("mica:" + place))
        .map(MicaReferencesTest::written)
        .toList();
  }

  private static String written(Reference reference) {
    return ReferenceFixtures.written(reference).replace("mica:", "");
  }

  private static Provision provision(String address) {
    return mica.provisions().stream()
        .filter(provision -> provision.address().toString().equals(address))
        .findFirst()
        .orElseThrow();
  }

  private static boolean isInsideAReference(Provision provision, int position) {
    return mica.structure().references().stream()
        .filter(reference -> reference.from().equals(provision.address()))
        .anyMatch(reference ->
            reference.position() <= position
                && position < reference.position() + reference.text().length());
  }
}
