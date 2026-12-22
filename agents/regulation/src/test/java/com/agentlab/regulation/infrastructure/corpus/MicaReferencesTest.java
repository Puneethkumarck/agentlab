package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.outsideAnyReference;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.toProvision;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.writtenFrom;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.application.config.CorpusProperties;
import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.DefinedTerm;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToDivision;

import java.nio.file.Path;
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
        "17(4)|16;18;20;21;24;35;41;42",
        "58(3)|22;23;24(3)",
        "49(6)|46",
        "48(1)|50;53",
        "35(1)|35(1)(b);35(1)(b);35(1)(c);67(3)",
        "4(5)|59;4(3)",
        "56(1)|43(1)",
        "55|Title III, Chapter 6;46(2);47(3)",
        "54|emd:7(1)",
        "54(b)|38(1)",
        "133(1)|131;132",
        "111(1)(d)|59;60;64;65;66;67;68;69;70;71;72;73;74;75;76;77;78;79;80;81;82;83",
        "50(1)|emd:12",
        "35(2)|35(1);Regulation (EU) No 575/2013: Articles 26 to 30;"
            + "Regulation (EU) No 575/2013: Article 36;Regulation (EU) No 575/2013: Article 46(4);"
            + "Regulation (EU) No 575/2013: Article 48",
      })
  void shouldLeadWhereTheLawSays(String from, String targets) {
    // when
    var references = writtenFrom(mica, from);

    // then
    assertThat(references).containsExactly(targets.split(";"));
  }

  @Test
  void shouldLeadToTheTitlesOfTheOtherActAndNotToItsOwn() {
    // when
    var targets =
        mica.structure().references().stream()
            .filter(reference -> reference.from().toString().equals("mica:48(3)"))
            .map(Reference::target);

    // then
    assertThat(targets)
        .containsExactly(
            new ToDivision("emd", "Title II"),
            new ToDivision("emd", "Title III"),
            new ToDivision("mica", "Title IV"));
  }

  @Test
  void shouldNotTakeAnotherActsArticlesForItsOwn() {
    // when
    var references = writtenFrom(mica, "35(2)");

    // then
    assertThat(references).doesNotContain("36", "46", "46(4)", "48");
  }

  @Test
  void shouldNotTakeTheSupervisorsArticle16ForItsOwn() {
    // when
    var toArticle16 =
        mica.structure().references().stream()
            .filter(reference -> reference.target().equals(toProvision("mica:16")))
            .map(Reference::text);

    // then
    assertThat(toArticle16).isNotEmpty().noneMatch(text -> text.contains(" of Regulation"));
  }

  @Test
  void shouldFindEveryArticleNamedByItsNumber() {
    // when
    var missed = outsideAnyReference(mica, NUMBERED_ARTICLE);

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
}
