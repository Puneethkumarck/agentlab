package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.reference;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.shopAct;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.toProvision;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.withArticleTitle;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.yardAct;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.test.fixtures.ReferenceFixtures;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ReferenceReaderTest {

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "as set out in Article 5 for shops|5",
        "under Article 3(1).|3(1)",
        "under Article 3(1), point (a), by then|3(1)(a)",
        "under Article 3(1), point (b)(ii)|3(1)(b)(ii)",
        "under Article 2, point (1)|2(1)",
        "under Article 3(1), first subparagraph, point (a)|3(1)(a)",
        "under Article 3(1), second subparagraph|3(1)",
        "under Article 110a|110a",
        "any risks that Article 5 aims to address|5",
        "under Article 5 of this Regulation|5",
        "Paragraph 1 applies|4(1)",
        "under paragraph 1 of this Article|4(1)",
        "under paragraph 1, point (b)|4(1)(b)",
        "under paragraph 1, first subparagraph, point (b), of this Article|4(1)(b)",
        "under paragraph 1 of Article 5|5(1)",
        "under point (a) of the first subparagraph of paragraph 1|4(1)(a)",
        "under point (a) of Article 3(1)|3(1)(a)",
        "under paragraph 1(b) of this Article|4(1)(b)",
        "under paragraph 1(b)|4(1)(b)",
      })
  void shouldReadASingleProvision(String text, String expected) {
    // given
    var act = shopAct(Map.of("4(2)", text));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references).extracting(ReferenceFixtures::written).containsExactly(expected);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "Articles 1 and 5|1;5",
        "Article 1 or 5|1;5",
        "Articles 1, 3(2) and 5(1)|1;3(2);5(1)",
        "Article 3(1) and (3)|3(1);3(3)",
        "Article 3(1) or Article 5(2)|3(1);5(2)",
        "Article 3(1), points (a) and (c), and Article 1|3(1)(a);3(1)(c);1",
        "paragraphs 1 and 3 of this Article|4(1);4(3)",
        "Article 1, the sixth subparagraph of Article 3(3), Article 5(2) and Article 2|1;3(3);5(2);2",
        "paragraph 3 and the first subparagraph of paragraph 1|4(3);4(1)",
        "paragraph 1 of this Article and Article 5(1)|4(1);5(1)",
        "Articles 3 to 5|3;4;5",
        "Articles 1, 110 to 111|1;110;110a;111",
        "Article 3(1) to (3)|3(1);3(2);3(3)",
        "paragraphs 1 to 3|4(1);4(2);4(3)",
        "Article 3(1), points (a) to (c)|3(1)(a);3(1)(b);3(1)(c)",
      })
  void shouldReadListsAndRanges(String text, String expected) {
    // given
    var act = shopAct(Map.of("4(2)", text));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly(expected.split(";"));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "4(1)(b)|under point (a)|4(1)(a)",
        "4(1)|For the purposes of point (a) of the first subparagraph|4(1)(a)",
        "4(1)|in the first subparagraph, point (b),|4(1)(b)",
        "2(2)|under point (1)|2(1)",
        "3(1)(b)(ii)|under point (i)|3(1)(b)(i)",
        "3(1)(b)(ii)|under point (c)|3(1)(c)",
        "4(2)|under point (a)|not understood: point (a)",
        "4(3)|the duty in point (2) applies|not understood: point (2)",
        "2|under paragraph 1|not understood: paragraph 1",
      })
  void shouldReadAProvisionFromWhereItIsNamed(String place, String text, String expected) {
    // given
    var act = shopAct(Map.of(place, text));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references).extracting(ReferenceFixtures::written).containsExactly(expected);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "Article 5 applies. Paragraph 1 of that Article does not.|5;5(1)",
        "Article 5(2) applies, and that Article is final|5(2);5",
        "under paragraph 1, by that paragraph|4(1);4(1)",
        "under paragraphs 1 to 3, beyond those paragraphs|4(1);4(2);4(3);4(1);4(2);4(3)",
        "under Article 4(1), point (a), and that point|4(1)(a);4(1)(a)",
        "under point (a) of paragraph 1 and paragraph 1(b), by that point|4(1)(a);4(1)(b);4(1)(b)",
        "under that Article|not understood: that Article",
        "Article 5 applies. That Article is final. Those Articles too.|5;5;5",
        "Under Article 5 it shall apply Article 44 thereof. Paragraph 1 of that Article applies."
            + "|5;not understood: Article 44 thereof;not understood: Paragraph 1 of that Article",
        "Articles 1 and 5, but paragraph 1 of that Article|1;5;not understood: paragraph 1 of that Article",
      })
  void shouldReadThatProvisionAsTheLastOneNamed(String text, String expected) {
    // given
    var act = shopAct(Map.of("4(2)", text));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly(expected.split(";"));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "complies with this Title and that|Title II",
        "the rules of this Chapter|Title II, Chapter 1",
        "under Title III|Title III",
        "under Titles I to III of this Regulation|Title I;Title II;Title III",
        "under Chapter 2 of this Title|Title II, Chapter 2",
        "under Chapter 2|Title II, Chapter 2",
        "Chapters 1 and 2 of Title II|Title II, Chapter 1;Title II, Chapter 2",
        "Title II, Chapter 2 shall apply|Title II, Chapter 2",
        "this Chapter and Chapter 2 of this Title|Title II, Chapter 1;Title II, Chapter 2",
        "under Chapter 7 of this Title|not understood: Chapter 7 of this Title",
      })
  void shouldReadATitleOrChapterAsOnePlace(String text, String expected) {
    // given
    var act = shopAct(Map.of("4(2)", text));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly(expected.split(";"));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "Articles 1 to 5 of Regulation (EU) No 1093/2010|Regulation (EU) No 1093/2010: Articles 1 to 5",
        "Article 4(1), point (2), of Directive 2014/65/EU|Directive 2014/65/EU: Article 4(1), point (2)",
        "Article 3(1) and Article 5 of Directive 2014/65/EU"
            + "|Directive 2014/65/EU: Article 3(1);Directive 2014/65/EU: Article 5",
        "Article 1 of Regulation (EU) 2017/1129 and Article 5 of Regulation (EU) No 1095/2010"
            + "|Regulation (EU) 2017/1129: Article 1;Regulation (EU) No 1095/2010: Article 5",
        "paragraph 1 of this Article and Article 5 of Directive 2014/65/EU"
            + "|4(1);Directive 2014/65/EU: Article 5",
        "Articles 1 and 5, respectively, of Directive 2004/109/EC|Directive 2004/109/EC: Articles 1 and 5",
        "Titles II and III of Directive 2009/110/EC|Directive 2009/110/EC: Titles II and III",
        "Section B, point (1), of Annex I to Directive 2014/65/EU"
            + "|Directive 2014/65/EU: Section B, point (1), of Annex I",
        "In Article 1(2) of Regulation (EU) No 1093/2010, the first subparagraph is replaced"
            + "|Regulation (EU) No 1093/2010: Article 1(2)",
        "Article 2 of Directive 2009/65/EC of the European Parliament and of the Council"
            + "|Directive 2009/65/EC: Article 2",
        "Article 26 of Commission Directive 2006/73/EC|Directive 2006/73/EC: Article 26",
        "Article 2(1), second sentence, of Directive 2014/65/EU"
            + "|Directive 2014/65/EU: Article 2(1), second sentence",
        "Annexes I and II to Directive 2009/138/EC|Directive 2009/138/EC: Annexes I and II",
        "point (3), of the Annex to Regulation (EU) No 909/2014"
            + "|Regulation (EU) No 909/2014: point (3), of the Annex",
      })
  void shouldKeepAPlaceInAnotherActWithTheAct(String text, String expected) {
    // given
    var act = shopAct(Map.of("4(2)", text));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly(expected.split(";"));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "Regulation (EU) No 575/2013 applies, without Article 1 and Article 5 of that Regulation"
            + "|Regulation (EU) No 575/2013: Article 1;Regulation (EU) No 575/2013: Article 5",
        "Regulation (EU) No 575/2013 and Directive 2014/65/EU, with Article 5 of that Regulation"
            + "|Regulation (EU) No 575/2013: Article 5",
        "Article 17 of Directive 2014/65/EU, and paragraph 6 of that Article"
            + "|Directive 2014/65/EU: Article 17;Directive 2014/65/EU: paragraph 6 of Article 17",
        "under Article 5 of that Directive|not understood: Article 5 of that Directive",
        "Article 12(1) of Directive 2014/65/EU, and paragraph 2 of that Article"
            + "|Directive 2014/65/EU: Article 12(1);Directive 2014/65/EU: paragraph 2 of Article 12",
        "Articles 3 and 5 of Directive 2014/65/EU, and by that Article"
            + "|Directive 2014/65/EU: Articles 3 and 5;not understood: that Article",
        "Under paragraph 1 and Article 12(4) of Directive 2014/65/EU, by that paragraph"
            + "|4(1);Directive 2014/65/EU: Article 12(4);Directive 2014/65/EU: Article 12(4)",
      })
  void shouldReadThatRegulationAsTheLastOneNamed(String text, String expected) {
    // given
    var act = shopAct(Map.of("4(2)", text));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly(expected.split(";"));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "Article 7 of Decision 1999/468/EC applies, with regard to Article 5 thereof"
            + "|Decision 1999/468/EC: Article 7;Decision 1999/468/EC: Article 5",
        "Article 1 of Directive 2014/65/EU, with acts under Article 3(1), Article 4 and Article 5 thereof"
            + "|Directive 2014/65/EU: Article 1;Directive 2014/65/EU: Article 3(1);"
            + "Directive 2014/65/EU: Article 4;Directive 2014/65/EU: Article 5",
        "Directive 2014/65/EU applies. Article 5 thereof does not.|not understood: Article 5 thereof",
        "Directive 2014/65/EU and this Regulation apply, but not Article 5 thereof"
            + "|not understood: Article 5 thereof",
        "Regulation (EU) No 575/2013 and Directive 2014/65/EU apply, and with that Regulation Article 5 thereof"
            + "|not understood: Article 5 thereof",
        "Directive 2014/65/EU and the Treaty apply, in particular Article 5 thereof"
            + "|not understood: Article 5 thereof",
        "Having regard to Directive 2014/65/EU and to the TFEU, and to Article 5 thereof"
            + "|not understood: Article 5 thereof",
        "Directives 2014/65/EU and 2013/36/EU apply, without Article 5 thereof"
            + "|not understood: Article 5 thereof",
        "Directive 2014/65/EU applies, and Regulation (EU) 2018/9 with Article 5 thereof"
            + "|Regulation (EU) 2018/9: Article 5",
      })
  void shouldReadThereofAsTheActNamedBeforeItInTheSentence(String text, String expected) {
    // given
    var act = shopAct(Map.of("4(2)", text));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly(expected.split(";"));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "Article 1(1) of Directive (EU) 2018/9|yard:1(1)",
        "Articles 1 and 2 of Directive (EU) 2018/9|yard:1;yard:2",
        "Title I of Directive (EU) 2018/9|Title I",
        "Directive (EU) 2018/9 applies, without Article 2 of that Directive|yard:2",
        "Directive (EU) 2018/9 applies, without Article 2 thereof|yard:2",
        "Article 5 of Directive (EU) 2018/9|not understood: Article 5 of Directive (EU) 2018/9",
        "Article 1(2) of Directive (EU) 2018/9|not understood: Article 1(2) of Directive (EU) 2018/9",
        "Article 1 of Regulation (EU) 2018/9|Regulation (EU) 2018/9: Article 1",
      })
  void shouldLeadIntoAnotherHeldActOnlyWhereItHoldsTheProvision(String text, String expected) {
    // given
    var act = shopAct(Map.of("4(2)", text));

    // when
    var references = new ReferenceReader(List.of(act, yardAct())).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly(expected.split(";"));
  }

  @Test
  void shouldKnowTheActNamedInAnEarlierPointOfTheSameParagraph() {
    // given
    var act =
        shopAct(
            Map.of(
                "3(1)(a)", "as in Article 2, point (4), of Regulation (EU) 2023/2859;",
                "3(1)(b)(i)", "as in Article 7(4) of that Regulation;",
                "3(2)", "as in Article 7(4) of that Regulation."));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly(
            "Regulation (EU) 2023/2859: Article 2, point (4)",
            "Regulation (EU) 2023/2859: Article 7(4)",
            "not understood: Article 7(4) of that Regulation");
  }

  @Test
  void shouldResolveAHeldActNamedByItsNumber() {
    // given
    var act =
        shopAct(Map.of("4(2)", "as defined in Article 3(1), point (a), of Regulation (EU) 2019/7"));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references).extracting(ReferenceFixtures::written).containsExactly("3(1)(a)");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Article 99",
        "Article 3(9)",
        "Articles 1, 5 and 99",
        "Articles 1 to 99",
        "Articles 1, 5 Article 3(1)",
        "Articles 3 and 5, point (a)",
        "Article 3(1), point (a), and point (c)",
        "Article 5 TFEU",
        "Article 5 of the Treaty",
        "Article 5 of the Directive",
        "Article 1 of the same Directive",
        "Article 2 of Commission Recommendation 2003/361/EC",
        "Article 1 of Council Framework Decision 2008/841/JHA",
        "Article 3 of the Staff Regulations",
        "Article 5 of Directive 2014/65/EU and Article 3 of the Staff Regulations",
        "Article 3 of Protocol No 4",
        "Article 5 of its Rules",
        "Annex I to the Protocol",
        "Article 5 of those Regulations",
        "that Title",
        "those Chapters",
      })
  void shouldRecordWhatItCannotReadWhole(String text) {
    // given
    var act = shopAct(Map.of("4(2)", "under " + text + "."));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly("not understood: " + text);
  }

  @Test
  void shouldRecordAnAnnexOfTheAct() {
    // given
    var act = shopAct(Map.of("4(2)", "listed in Annex V or VI, and in Section A of Annex I"));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly("Annex V", "Annex VI", "Annex I");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "For the purposes of this Article, this paragraph and this Regulation",
        "Regulation (EU) No 575/2013 applies",
        "the first subparagraph applies",
        "at this point, 5 articles",
      })
  void shouldNotTakeOtherWordsForAReference(String text) {
    // given
    var act = shopAct(Map.of("4(2)", text));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references).isEmpty();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "in accordance with Article 5, 20 working days before|5",
        "in accordance with Article 5 and 30 June 2024|5",
        "the notice under Article 5(1) to the Commission|5(1)",
        "under Article 5 and the rules|5",
      })
  void shouldStopWhereTheReferenceEnds(String text, String expected) {
    // given
    var act = shopAct(Map.of("4(2)", text));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references).extracting(ReferenceFixtures::written).containsExactly(expected);
  }

  @Test
  void shouldNotResolveWhatAnAmendmentSaysOfAnotherLaw() {
    // given
    var act =
        shopAct(
            Map.of(
                "111",
                """
                Article 5 of Directive 2013/36/EU is replaced by the following:
                ‘Shops shall comply with Article 1.
                They shall comply with Article 3 of Regulation (EU) 2019/7.’.\
                """));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly("Directive 2013/36/EU: Article 5", "not understood: Article 1", "3");
  }

  @Test
  void shouldNotResolveAnAmendmentThatIsSplitIntoPoints() {
    // given
    var act =
        shopAct(
            Map.of(
                "3(1)", "Directive 2013/36/EU is amended as follows:",
                "3(1)(a)", "in Article 4, paragraph 1 is replaced;",
                "3(1)(b)(i)", "‘Shops shall comply with Article 1;",
                "3(2)", "Article 5 applies."));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly(
            "not understood: Article 4, paragraph 1", "not understood: Article 1", "5");
  }

  @Test
  void shouldNotResolveWordsInQuotationMarks() {
    // given
    var act = shopAct(Map.of("4(2)", "The words ‘Article 5’ are printed as in Article 1."));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly("not understood: Article 5", "1");
  }

  @Test
  void shouldNotResolveAnythingWithoutAnActInAnArticleOfAmendments() {
    // given
    var act =
        withArticleTitle(
            shopAct(Map.of("111", "Article 5 is deleted.")), "Amendments to Directive 2013/36/EU");

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly("not understood: Article 5");
  }

  @Test
  void shouldRecordARangeOfAnnexesAsOne() {
    // given
    var act = shopAct(Map.of("4(2)", "listed in Annexes I to III"));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .extracting(ReferenceFixtures::written)
        .containsExactly("Annexes I to III");
  }

  @Test
  void shouldGiveAReferenceToTheProvisionWhoseOwnTextHoldsIt() {
    // given
    var act = shopAct(Map.of("4(1)", "Shops, see Article 5:", "4(1)(b)", "see Articles 1 and 2;"));

    // when
    var references = new ReferenceReader(List.of(act)).read(act);

    // then
    assertThat(references)
        .containsExactly(
            reference("shop:4(1)", 11, "Article 5", toProvision("shop:5")),
            reference("shop:4(1)(b)", 4, "Articles 1 and 2", toProvision("shop:1")),
            reference("shop:4(1)(b)", 4, "Articles 1 and 2", toProvision("shop:2")));
  }
}
