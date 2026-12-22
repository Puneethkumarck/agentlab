package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.UsActFixtures.details;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.harbourSaying;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.law;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.section;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.writtenReferences;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.regulation.domain.corpus.Reference;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class UsReferencesTest {

  private static final String LINK = "<ref href=\"/us/usc/t12/s1813\">12 U.S.C. 1813</ref>";

  private final UsActReader reader = new UsActReader();

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "4/b|under section 5, by then|5",
        "4/b|under section 4(a)(1)(A)|4(a)(1)(A)",
        "4/b|Section 5 applies|5",
        "4/b|under section 5 of this Act|5",
        "4/b|under section 4(a) of the Harbour Act|4(a)",
        "4/b|under subsection (a)|4(a)",
        "4/a|under paragraph (1)|4(a)(1)",
        "4/a/2|under paragraph (1)(A)|4(a)(1)(A)",
        "4/a/1/A/i|under clause (ii)|4(a)(1)(A)(ii)",
        "4/a/1/A/i/I|under clause (ii)|4(a)(1)(A)(ii)",
        "4/a/1/A/i/I|under subparagraph (B)|4(a)(1)(B)",
        "4/a/2/B|under subparagraph (A)|4(a)(2)(A)",
        "4/a/2/B|under subparagraph (A) of paragraph (1)|4(a)(1)(A)",
        "2/2|under paragraph (1)|2(1)",
        "4/b|under subparagraph (A) of section 4(a)(2)|4(a)(2)(A)",
        "4/a/2|under paragraph (1) of this subsection|4(a)(1)",
        "4/a/1/A/i|under clause (ii) of this subparagraph|4(a)(1)(A)(ii)",
      })
  void shouldClimbFromWhereTheReferenceStands(String from, String text, String expected) {
    // when
    var act = reader.read(details(), harbourSaying(Map.of(from, text)));

    // then
    assertThat(writtenReferences(act)).containsExactly(expected);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "4/b|under sections 2 and 5|2;5",
        "4/a|under paragraph (1) or (2)|4(a)(1);4(a)(2)",
        "4/a|under paragraphs (1), and (2)|4(a)(1);4(a)(2)",
        "4/a/1/A|under clauses (i) through (iii)|4(a)(1)(A)(i);4(a)(1)(A)(ii);4(a)(1)(A)(iii)",
        "4/a/2/A|under clauses (iii) and (iv) of paragraph (1)(A)|4(a)(1)(A)(iii);4(a)(1)(A)(iv)",
        "4/b|under subsection (a) and section 5|4(a);5",
        "4/b|under subparagraphs (A) and (B) of section 4(a)(1) and section 5 of this Act"
            + "|4(a)(1)(A);4(a)(1)(B);5",
      })
  void shouldReadListsAndRanges(String from, String text, String expected) {
    // when
    var act = reader.read(details(), harbourSaying(Map.of(from, text)));

    // then
    assertThat(writtenReferences(act)).containsExactly(expected.split(";"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "under this section and that paragraph",
        "under such subsection",
        "the sections of the quay",
      })
  void shouldFindNoReferenceWithoutALabel(String text) {
    // when
    var act = reader.read(details(), harbourSaying(Map.of("4/b", text)));

    // then
    assertThat(act.structure().references()).isEmpty();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "under section 99|section 99",
        "under section 4(a)(9)|section 4(a)(9)",
        "under clause (i)|clause (i)",
        "under section 5 of that Act|section 5 of that Act",
        "under section 208 of that title|section 208 of that title",
        "under chapter 53 of such title|chapter 53 of such title",
        "under title I of this Act|title I of this Act",
        "under title I of the Harbour Act|title I of the Harbour Act",
        "as defined in such section 5|section 5",
        "section 5 of the Act|section 5 of the Act",
        "under subsection (a) of the first schedule|subsection (a) of the first schedule",
      })
  void shouldNotGuessWhatItCannotRead(String text, String expected) {
    // when
    var act = reader.read(details(), harbourSaying(Map.of("4/b", text)));

    // then
    assertThat(writtenReferences(act)).containsExactly("not understood: " + expected);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "section 5 of the Canal Act|Canal Act: section 5",
        "section 5 of the Canal Act of 1934 (LINK)|Canal Act of 1934: section 5 (12 U.S.C. 1813)",
        "sections 2 and 5 of the Canal and Lock Act|Canal and Lock Act: sections 2 and 5",
        "section 2 or section 5 of the Canal Act|Canal Act: section 2 or section 5",
        "subsections (e) and (g) of section 5 the Canal Act|"
            + "Canal Act: subsections (e) and (g) of section 5",
        "title LXII of the Revised Statutes|Revised Statutes: title LXII",
        "section 5(c) of title 18, United States Code|"
            + "United States Code: section 5(c) of title 18",
        "chapter 2 of title I of Public Law 91–508 (LINK)|"
            + "Public Law 91–508: chapter 2 of title I (12 U.S.C. 1813)",
        "the Canal Act (LINK)|Canal Act: 12 U.S.C. 1813",
        "a bank (LINK)|United States Code: 12 U.S.C. 1813",
        "The Canal Act (LINK) is amended|Canal Act: 12 U.S.C. 1813",
        "sections 2.702 and 2.802 of title 5, Code of Federal Regulations|"
            + "Code of Federal Regulations: sections 2.702 and 2.802 of title 5",
        "section 5 of the Canal Act (Public Law 91–508; 84 Stat. 11)|"
            + "Canal Act: section 5 (Public Law 91–508; 84 Stat. 11)",
        "the Harbour Commission, the Canal Act (LINK) applies|Canal Act: 12 U.S.C. 1813",
        "The Board and the Canal Act (LINK) apply|Canal Act: 12 U.S.C. 1813",
        "section 5 of the Canal Act Amendments of 1970 (LINK)|"
            + "Canal Act Amendments of 1970: section 5 (12 U.S.C. 1813)",
        "The Canal Act is old. See section 5 of the Act (LINK)|Canal Act: section 5 (12 U.S.C. 1813)",
        "see <ref href='/us/stat/84/11'>84 Stat. 11</ref>|84 Stat. 11: 84 Stat. 11",
        "the Canal Act (Public Law 91–508)|Canal Act: Public Law 91–508",
      })
  void shouldKeepAnotherLawOutside(String text, String expected) {
    // when
    var act = reader.read(details(), harbourSaying(Map.of("4/b", text.replace("LINK", LINK))));

    // then
    assertThat(writtenReferences(act)).containsExactly(expected);
  }

  @Test
  void shouldResolveAPlaceOfItsOwnJoinedToASectionOfAnotherLaw() {
    // given
    var file = harbourSaying(Map.of("4/b", "under subsection (a) and section 5 of the Canal Act"));

    // when
    var act = reader.read(details(), file);

    // then
    assertThat(writtenReferences(act)).containsExactly("4(a)", "Canal Act: section 5");
  }

  @Test
  void shouldReadOnlyNamedLawsWhereAnotherLawIsAmended() {
    // given
    var amendment =
        "<subsection role=\"instruction\" identifier=\"/us/pl/1/2/s4/a\"><num value=\"a\">(a) </num>"
            + "<chapeau>Section 5 of the Canal Act is amended—</chapeau>"
            + "<paragraph identifier=\"/us/pl/1/2/s4/a/1\"><num value=\"1\">(1) </num>"
            + "<content>in subsection (a), by adding “<quotedText>under section 4 of the Harbour"
            + " Act</quotedText>”.</content></paragraph></subsection>";

    // when
    var act = reader.read(details(), law(section("4", amendment)));

    // then
    assertThat(writtenReferences(act))
        .containsExactly("Canal Act: section 5", "not understood: subsection (a)", "4");
  }

  @Test
  void shouldKeepWhereInTheOwnTextAReferenceStands() {
    // given
    var file = harbourSaying(Map.of("4/a/2", "A bank (" + LINK + ") under section 5 pays."));

    // when
    var act = reader.read(details(), file);

    // then
    assertThat(act.structure().references())
        .extracting(Reference::text, Reference::position)
        .containsExactly(tuple("12 U.S.C. 1813", 8), tuple("section 5", 30));
  }
}
