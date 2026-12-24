package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.outsideAnyReference;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.term;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.writtenFrom;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.corpus.Act;

import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PaymentServicesReferencesTest {

  private static Act law;

  @BeforeAll
  static void read() {
    law = CorpusFolders.reading(Path.of("corpus")).read().getLast();
  }

  @Test
  void shouldMissNoPlaceTheActNames() {
    // given
    var named =
        Pattern.compile(
            "(?i)\\b(?:articles? \\d|(?:paragraph|item)s? \\((?:\\d+|[ivxl]+|[a-z])\\)|article, paragraph \\d|chapter [IVX]+\\b"
                + "|(?:preceding|following) (?:\\w+ )?(?:article|paragraph|item|chapter|section)\\b"
                + "|preceding (?:\\w+ )?(?:article|paragraph|item)s"
                + "|(?:that|those) (?:article|paragraph|item)s?\\b)");

    // when
    var missed = outsideAnyReference(law, named);

    // then
    assertThat(missed).isEmpty();
  }

  @Test
  void shouldMissNoOrderTheActNames() {
    // given
    var named =
        Pattern.compile("(?:Cabinet|Office|Justice|Finance) Order|order of the competent ministry");

    // when
    var missed = outsideAnyReference(law, named);

    // then
    assertThat(missed).isEmpty();
  }

  @Test
  void shouldDefineEachTermWhereTheActDoes() {
    // given
    var expected =
        List.of(
            term("electronic payment instrument", "psa:2(5)"),
            term("electronic payment instruments services", "psa:2(10)"),
            term("exchange of electronic payment instruments, etc.", "psa:2(10)"),
            term("management of electronic payment instruments", "psa:2(10)"),
            term("Banking Act, etc.", "psa:2(31)"),
            term("complaint processing measures", "psa:51-4(4)"),
            term("complaint processing measures", "psa:62-16(4)"),
            term("complaint processing measures", "psa:63-12(4)"));

    // when
    var terms = law.structure().terms();

    // then
    assertThat(terms).hasSize(57).containsAll(expected);
  }

  @Test
  void shouldNotShortenANameThatAFullStopCutsInTwo() {
    // when
    var references = writtenFrom(law, "2(31)");

    // then
    assertThat(references).contains("not understood: Cooperatives Act");
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "20(4)|Companies Act: Article 940, paragraph (1);Companies Act: Article 9"
            + "40, paragraph (1), item (iii);Companies Act: Article 940, paragraph (3);"
            + "Companies Act: Article 941;Companies Act: Article 946;Companies Act: Art"
            + "icle 947;Companies Act: Article 951, paragraph (2);Companies Act: Articl"
            + "e 953;Companies Act: Article 955;20(2);Cabinet Order",
        "68(1)|Companies Act: Article 331, paragraph (2);Companies Act: Article 3"
            + "35, paragraph (1);Companies Act: Article 332, paragraph (2);Companies Ac"
            + "t: Article 334, paragraph (1);Companies Act: Article 336, paragraph (2);"
            + "Companies Act: Article 402, paragraph (5)",
        "99(3)|99(1);99(1)(v);99(1)(vi);99(1)(vii);99(1)(v);99(1)(vi);99(1)(vii);"
            + "Banking Act: Article 52-67, paragraph (4);Banking Act: Article 52-67, pa"
            + "ragraph (5);101(1)",
        "114(1)(iii)|Companies Act: Article 955, paragraph (1);20(4);61(7);62-25("
            + "7);not understood: Article, paragraph 63-20 (7);Ministry of Justice Orde"
            + "r;Companies Act: Article 955, paragraph (1);Companies Act: Article 955, "
            + "paragraph (1);Companies Act: Article 955, paragraph (1)"
      })
  void shouldLeadWhereTheLawSays(String from, String targets) {
    // when
    var references = writtenFrom(law, from);

    // then
    assertThat(references).containsExactly(targets.split(";"));
  }

  @Test
  void shouldNotRepairASlipOfTheTranslation() {
    // when
    var references = writtenFrom(law, "63-23(1)");

    // then
    assertThat(references).contains("not understood: Article 2, paragraph (xviii)");
  }

  @Test
  void shouldNotTakeTheBankingActsArticle2ForItsOwn() {
    // when
    var references = writtenFrom(law, "101(1)");

    // then
    assertThat(references)
        .containsExactly(
            "Banking Act: Article 2, paragraph (28) through Article 2, paragraph (32)",
            "Banking Act: Article 52-63 through Article 52-83",
            "Banking Act",
            "101(2)",
            "101(2)");
  }
}
