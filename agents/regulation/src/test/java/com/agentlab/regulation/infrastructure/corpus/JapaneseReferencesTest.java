package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.act;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.article;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.details;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.harbour;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.item;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.row;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.subItem;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.table;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.term;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.writtenFrom;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class JapaneseReferencesTest {

  private final JapaneseActReader reader = new JapaneseActReader();

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "5(1)|under Article 2|2",
        "5(1)|under Article 2, paragraph (2)|2(2)",
        "5(1)|under Article 2-2, paragraph (1)|2-2(1)",
        "5(1)|under Article 2, paragraph (2), item (iv), (a)|2(2)(iv)(a)",
        "5(1)|under Article 1, item (ii)|1(1)(ii)",
        "5(1)|under Article 2, paragraph (2), items (i) and (iii)|2(2)(i);2(2)(iii)",
        "5(1)|under Article 2, paragraph (1) or (3)|2(1);2(3)",
        "5(1)|under Articles 1, 2 and 3|1;2;3",
        "5(1)|under Articles 1 through 3|1;2;2-2;3",
        "5(1)|under Article 1 through Article 3|1;2;2-2;3",
        "5(1)|under Article 2-2 through Article 4, paragraph (1)|2-2;3;4(1)",
        "5(1)|under Article 2, paragraph (2), item (ii) through (iv)|2(2)(ii);2(2)(iii);2(2)(iv)",
        "5(1)|under Article 2, paragraph (2), item (i), (ii), or (iv) through (iv)|2(2)(i);2(2)(ii);2(2)(iv)",
        "5(1)|under Article 2, paragraph (1) and paragraph (3), Article 3 and Article 4|2(1);2(3);3;4",
        "5(1)|under Article 2, paragraph (2), item (i) or item (ii)|2(2)(i);2(2)(ii)",
        "5(1)|in any of the items of Article 2, paragraph (2)|2(2)",
        "5(1)|under the proviso to Article 4, paragraph (1)|4(1)",
        "2(3)|under paragraph (1)|2(1)",
        "2(3)|under paragraph (2), item (ii)|2(2)(ii)",
        "2(2)(i)|under item (iii)|2(2)(iii)",
        "2(2)|under item (iii)|2(2)(iii)",
        "2(2)(iv)(a)|under paragraph (1)|2(1)",
        "5(1)|under Article 2 (excluding paragraphs (1) and (3))|2;2(1);2(3)",
        "5(1)|under Article 2, paragraph (2) (limited to the part pertaining to item (iii))|2(2);2(2)(iii)",
        "5(1)|under Article 4 (excluding the items of paragraph (1) and the items of paragraph (2))|4;4(1);4(2)",
        "2(3)|under Article 4 (hereinafter so called in paragraph (1))|4;2(1)",
        "1(1)|under Chapter II|Chapter II",
        "4(1)|in this Chapter|Chapter II",
        "4(1)|under Section 1|Chapter II, Section 1",
        "4(1)|in this Section|Chapter II, Section 2",
        "5(1)|under Article 3, Chapter I, and Article 4|3;Chapter I;4",
        "5(1)|under Articles 1 and 2 as applied mutatis mutandis|1;2",
        "5(1)|under Articles 1 through 3 as they stand|1;2;2-2;3",
        "5(1)|under Article 2 (excluding paragraph (2)) through Article 4|2;2-2;3;4;2(2)",
        "5(1)|under paragraph (1) of Article 2 through paragraph (3) of Article 2|2(1);2(2);2(3)"
      })
  void shouldReadAPlaceByNumber(String from, String text, String expected) {
    // when
    var act = reader.read(details(), harbour(Map.of(from, text)));

    // then
    assertThat(writtenFrom(act, from)).containsExactly(expected.split(";"));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "2(3)|under the preceding paragraph|2(2)",
        "2(2)(ii)|under the preceding paragraph|2(1)",
        "2(2)(ii)|under the preceding item|2(2)(i)",
        "2(2)(ii)|under the following item|2(2)(iii)",
        "2(2)(iv)|in the preceding three items|2(2)(i);2(2)(ii);2(2)(iii)",
        "2(2)(iv)(b)|under the preceding item|2(2)(iii)",
        "2(3)|in the preceding two paragraphs|2(1);2(2)",
        "2(1)|in the following two paragraphs|2(2);2(3)",
        "2-2(1)|under the preceding Article|2",
        "2(2)|under paragraph (1) of the following Article|2-2(1)",
        "2-2(1)|under paragraph (1) or (2) of the preceding Article|2(1);2(2)",
        "3(1)|in the items of paragraph (1) of the preceding Article|2-2(1)",
        "2(1)|under item (ii) of the preceding Article|1(1)(ii)",
        "2-2(2)|under paragraph (2), item (iv), (a) through (b) of the preceding Article|2(2)(iv)(a);2(2)(iv)(b)",
        "4(2)|under the following Article and Article 1|5;1",
        "2-2(1)|the following Article through Article 4, paragraph (1)|3;4(1)",
        "2(3)|paragraph (1) through the preceding paragraph|2(1);2(2)",
        "4(1)|Article 2, paragraphs (1) through (2) of the preceding Article|2;not understood: paragraphs (1) through (2) of the preceding Article",
        "3(1)|Article 1, paragraphs (1) through (2) of the preceding Article, the following Article|1;2-2(1);2-2(2);4",
        "5(1)|under Article 2, paragraph (1), or paragraph (3) of that Article|2(1);2(3)",
        "5(1)|Article 2, paragraph (1) applies; paragraph (3) of that Article does not|2(1);2(3)",
        "5(1)|Article 2, paragraph (2) applies; items (i) through (ii) or item (iv) of that paragraph do not|2(2);2(2)(i);2(2)(ii);2(2)(iv)",
        "2(3)|the preceding paragraph applies, and so does that paragraph|2(2);2(2)",
        "5(1)|Article 2, paragraph (2), items (i) and (ii) apply, and those items stay|2(2)(i);2(2)(ii);2(2)(i);2(2)(ii)",
        "5(1)|the first sentence of Article 4, paragraph (1) and Article 1, and in that Article|4(1);1;1",
        "5(1)|Article 2, paragraph (1) as applied mutatis mutandis pursuant to Article 4, paragraph (2), and that paragraph|2(1);4(2);2(1)",
        "5(1)|Article 2, paragraph (1) (meaning the light in Article 4, paragraph (2)), and that Article|2(1);4(2);2",
        "5(1)|under Article 4, paragraph (1); it is confirmed that paragraph (1) applies|4(1);5(1)",
        "5(1)|under Article 1, under Article 9, paragraph (2), and in that Article|1;not understood: Article 9, paragraph (2);not understood: that Article",
        "2(3)|under item (i) of the preceding paragraph through item (iii) of that paragraph|2(2)(i);2(2)(ii);2(2)(iii)",
        "1(1)|in this Chapter and the following Chapter|Chapter I;Chapter II",
        "4(1)|in the preceding Section and the preceding Chapter|Chapter II, Section 1;Chapter I",
        "4(1)|in the following Chapter|not understood: following Chapter"
      })
  void shouldReadAPlaceByPosition(String from, String text, String expected) {
    // when
    var act = reader.read(details(), harbour(Map.of(from, text)));

    // then
    assertThat(writtenFrom(act, from)).containsExactly(expected.split(";"));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "5(1)|under Article 2 of the Banking Act|Banking Act: Article 2",
        "5(1)|under Article 2, paragraph (2), item (i) of the Banking Act (Act No. 59 of 1981)|Banking Act: Article 2, paragraph (2), item (i)",
        "5(1)|under Article 2 of Financial Instruments and Exchange Act|Financial Instruments and Exchange Act: Article 2",
        "5(1)|under Article 1, paragraph (1) of the Act on Engagement in Trust Business by Financial Institutions (Act No. 43 of 1943)|Act on Engagement in Trust Business by Financial Institutions: Article 1, paragraph (1)",
        "5(1)|under Article 2, paragraph (1) through Article 2, paragraph (3) and Article 3 through Article 4 of the Banking Act|Banking Act: Article 2, paragraph (1) through Article 2, paragraph (3);Banking Act: Article 3 through Article 4",
        "5(1)|under Article 2, paragraph (1) (limited to the part pertaining to item (iii)) and Article 3 of the Companies Act|Companies Act: Article 2, paragraph (1);Companies Act: Article 2, paragraph (1), item (iii);Companies Act: Article 3",
        "5(1)|under Article 2 (including as applied under Article 3 of the Companies Act), Article 4 and the proviso to Article 5 of that Act|Companies Act: Article 2;Companies Act: Article 3;Companies Act: Article 4;Companies Act: Article 5",
        "5(1)|under Article 2 (excluding Article 3, items (vii) and (viii)) of the Harbour Act|Harbour Act: Article 2;Harbour Act: Article 3, item (vii);Harbour Act: Article 3, item (viii)",
        "5(1)|under Article 2, paragraph (2) of the Trust Business Act (Act No. 154 of 2004) or in paragraph (6) of that Article|Trust Business Act: Article 2, paragraph (2);Trust Business Act: Article 2, paragraph (6)",
        "5(1)|under Article 2 of the Companies Act, and under Article 3 of that Act and Article 4|Companies Act: Article 2;Companies Act: Article 3;4",
        "5(1)|under Article 940, (1) and Article 951 (2) of the Companies Act|Companies Act: Article 940, paragraph (1);Companies Act: Article 951, paragraph (2)",
        "5(1)|Chapter III of the Administrative Procedure Act does not apply|Administrative Procedure Act: Chapter III",
        "5(1)|under the Installment Sales Act (Act No. 159 of 1961)|Installment Sales Act",
        "5(1)|this Act, the Banking Act, or the Act on the Protection of Personal Information (Act No. 57 of 2003)|Banking Act;Act on the Protection of Personal Information",
        "5(1)|under the Act on Measures Concerning Freezing, etc. of Ships under Resolution 1267, etc. (Act No. 1 of 2014)"
            + "|Act on Measures Concerning Freezing, etc. of Ships under Resolution 1267, etc.",
        "5(1)|the Act Regulating the Receipt of Contributions, the Receipt of Deposits, and Interest Rates, the Banking Act"
            + "|Act Regulating the Receipt of Contributions, the Receipt of Deposits, and Interest Rates;Banking Act",
        "5(1)|specified by Cabinet Office Order|Cabinet Office Order",
        "5(1)|by Cabinet Order, or order of the competent ministry|Cabinet Order;order of the competent ministry",
        "5(1)|by Cabinet Office Order and Ministry of Justice Order|Cabinet Office Order;Ministry of Justice Order",
        "5(1)|under the Lighthouse Act, as specified by Cabinet Order, and Article 5 of that Act|Lighthouse Act;Cabinet Order;Lighthouse Act: Article 5",
        "5(1)|This Act does not apply. Any Act may. The Lighthouse Act does|Lighthouse Act"
      })
  void shouldNameWhatStandsOutside(String from, String text, String expected) {
    // when
    var act = reader.read(details(), harbour(Map.of(from, text)));

    // then
    assertThat(writtenFrom(act, from)).containsExactly(expected.split(";"));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "1(1)|under the preceding Article",
        "5(1)|under the following Article",
        "2(1)|under the preceding paragraph",
        "2(3)|in the following paragraph",
        "2(2)(i)|in the preceding item",
        "2(2)(iv)|in the following item",
        "2(2)|under the preceding item",
        "2(2)(ii)|in the preceding two items",
        "5(1)|under Article 9",
        "5(1)|under Article 2, paragraph (xviii)",
        "5(1)|under Article 2, item (ii)",
        "5(1)|under that Article",
        "5(1)|under Chapter IX",
        "1(1)|in this Section",
        "5(1)|under paragraph (1) of that Act",
        "5(1)|under Article 3 of the Code of Civil Procedure",
        "5(1)|under Article 2, paragraph (1) of the Order for Enforcement",
        "5(1)|under a Medium Sized Enterprise. Cooperatives Act"
      })
  void shouldReportAPlaceTheActDoesNotHave(String from, String text) {
    // when
    var act = reader.read(details(), harbour(Map.of(from, text)));

    // then
    assertThat(writtenFrom(act, from)).singleElement().asString().startsWith("not understood: ");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "under Article 2 (excluding paragraph (2)) of the Code of Civil Procedure",
        "under the preceding two Articles (excluding paragraph (1))"
      })
  void shouldNotReadABracketAboutAPlaceItCannotTell(String text) {
    // when
    var act = reader.read(details(), harbour(Map.of("5(1)", text)));

    // then
    assertThat(writtenFrom(act, "5(1)")).last().asString().startsWith("not understood: paragraph");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "the following items",
        "this Article",
        "this paragraph, this item and this Act",
        "documents or other items",
        "the articles of incorporation",
        "another Act",
        "through wrongful means"
      })
  void shouldTakeNothingElseForAReference(String text) {
    // when
    var act = reader.read(details(), harbour(Map.of("2(2)", text)));

    // then
    assertThat(writtenFrom(act, "2(2)")).isEmpty();
  }

  @Test
  void shouldNotReadReplacementWordingFromWhereItIsQuoted() {
    // given
    var text =
        "In Article 2, paragraph (2), the phrase \"items of Article 4, paragraph (1)\" is replaced"
            + " with \"the preceding Article\", and paragraph (3) of that Article is left out.";

    // when
    var act = reader.read(details(), harbour(Map.of("5(1)", text)));

    // then
    assertThat(writtenFrom(act, "5(1)"))
        .containsExactly(
            "2(2)",
            "not understood: Article 4, paragraph (1)",
            "not understood: preceding Article",
            "2(3)");
  }

  @Test
  void shouldReadASubItemWhoseLabelLooksLikeAnItems() {
    // given
    var subItems =
        IntStream.rangeClosed(0, 8)
            .mapToObj(place -> subItem("(%c) lamp".formatted('a' + place)))
            .toArray(String[]::new);
    var lines =
        Stream.of(
                Stream.of(article("1  Light:"), item("(i) a lamp;"), item("(ii) any of these:")),
                Stream.of(subItems),
                Stream.of(article("2  Under Article 1, item (ii), (i).")))
            .flatMap(Function.identity())
            .toArray(String[]::new);

    // when
    var act = reader.read(details(), act(lines));

    // then
    assertThat(writtenFrom(act, "2(1)")).containsExactly("1(1)(ii)(i)");
  }

  @Test
  void shouldNameAnOrderInReplacementWordingButNotReadItsPlaces() {
    // given
    var text = "The words \"by Cabinet Order under Article 2\" are left out.";

    // when
    var act = reader.read(details(), harbour(Map.of("5(1)", text)));

    // then
    assertThat(writtenFrom(act, "5(1)"))
        .containsExactly("Cabinet Order", "not understood: Article 2");
  }

  @Test
  void shouldReadTheFirstColumnOfATableAboutThisAct() {
    // given
    var file =
        act(
            article("1  Light it."),
            article("2  The words in the table below in the provisions as listed are replaced:"),
            table(
                row("Article 1", "lamp", "horn under Article 2"),
                row("Paragraph (1) of the preceding Article", "Article 1", "bell"),
                row("Row of Article 2 in the table of Article 1", "lamp", "bell")));

    // when
    var act = reader.read(details(), file);

    // then
    assertThat(writtenFrom(act, "2(1)"))
        .containsExactly(
            "1",
            "not understood: Article 2",
            "1(1)",
            "not understood: Article 1",
            "not understood: Article 2",
            "1");
  }

  @Test
  void shouldReadTheFirstColumnOfATableAboutAnotherLaw() {
    // given
    var file =
        act(
            article("1  Under Article 1, the words in the table below in the Banking Act change:"),
            table(row("Article 1, paragraph (1)", "Article 1", "bell")));

    // when
    var act = reader.read(details(), file);

    // then
    assertThat(writtenFrom(act, "1(1)"))
        .containsExactly(
            "1",
            "Banking Act",
            "Banking Act: Article 1, paragraph (1)",
            "not understood: Article 1");
  }

  @Test
  void shouldReadTheTermsTheActDefines() {
    // given
    var texts =
        Map.of(
            "2(1)", "The term \"lamp\" as used in this Act means a light.",
            "2(2)",
                "The term \"horn, etc.\" as used in this Chapter means a sound, the term \"bell\" as"
                    + " used in this Act means another, and the term \"siren\" as used in this Act means a third:",
            "2(3)", "The term a \"buoy\" as used in paragraph (1), item (ii) means a mark.",
            "4(1)", "The term \"lamp\" as used in the preceding Article means a light at sea.",
            "4(2)",
                "a mark (hereinafter referred to as the \"mark\") and the term \"horn\" is replaced");

    // when
    var act = reader.read(details(), harbour(texts));

    // then
    assertThat(act.structure().terms())
        .containsExactly(
            term("lamp", "beacon:2(1)"),
            term("horn, etc.", "beacon:2(2)"),
            term("bell", "beacon:2(2)"),
            term("siren", "beacon:2(2)"),
            term("buoy", "beacon:2(3)"),
            term("lamp", "beacon:4(1)"));
  }
}
