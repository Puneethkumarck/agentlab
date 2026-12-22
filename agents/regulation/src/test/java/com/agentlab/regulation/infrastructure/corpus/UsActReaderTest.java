package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.domain.corpus.ProvisionKind.CLAUSE;
import static com.agentlab.regulation.domain.corpus.ProvisionKind.PARAGRAPH;
import static com.agentlab.regulation.domain.corpus.ProvisionKind.SECTION;
import static com.agentlab.regulation.domain.corpus.ProvisionKind.SUBPARAGRAPH;
import static com.agentlab.regulation.domain.corpus.ProvisionKind.SUBSECTION;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.term;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.chapeau;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.content;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.details;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.heading;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.law;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.level;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.provision;
import static com.agentlab.regulation.test.fixtures.UsActFixtures.section;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class UsActReaderTest {

  private final UsActReader reader = new UsActReader();

  static Stream<Arguments> unreadable() {
    return Stream.of(
        Arguments.of("no section", law(), "harbour"),
        Arguments.of(
            "a level without a number",
            law(section("1", "<subsection identifier=\"/us/pl/1/2/s1/a\">x</subsection>")),
            "harbour:1"),
        Arguments.of(
            "a section without a heading",
            law("<section identifier=\"/us/pl/1/2/s1\"><num value=\"1\">SEC. 1.</num></section>"),
            "s1"),
        Arguments.of(
            "an identifier that differs from the number",
            law(section("1", level("subsection", "9/a", content("x")))),
            "harbour:1(a)"),
        Arguments.of(
            "an identifier that only starts like its section's",
            law(section("1", level("subsection", "10/a", content("x")))),
            "harbour:1(a)"),
        Arguments.of(
            "a section inside a title",
            law(section("1", content("x")), "<title>" + section("101", content("y")) + "</title>"),
            "harbour"),
        Arguments.of(
            "two provisions with one address",
            law(
                section(
                    "1",
                    level("subsection", "1/a", content("x"))
                        + level("subsection", "1/a", content("y")))),
            "harbour:1(a)"),
        Arguments.of(
            "text where none is expected", law(section("1", "stray" + content("x"))), "harbour:1"),
        Arguments.of(
            "an element that is not known",
            law(section("1", content("x") + "<table>x</table>")),
            "harbour:1"),
        Arguments.of("a provision without text", law(section("1", content(""))), "harbour:1"));
  }

  @Test
  void shouldMakeEveryLevelAProvisionWithItsKind() {
    // given
    var clause = level("clause", "4/a/1/A/i", content("a rope;"));
    var subparagraph = level("subparagraph", "4/a/1/A", chapeau("hold—") + clause);
    var paragraph =
        level(
            "paragraph", "4/a/1", heading("In general") + chapeau("A boat shall—") + subparagraph);
    var file = law(section("4", level("subsection", "4/a", heading("Ropes") + paragraph)));

    // when
    var act = reader.read(details(), file);

    // then
    assertThat(act.provisions())
        .containsExactly(
            provision(
                "harbour:4",
                SECTION,
                "(a) Ropes.—\n(1) In general.—A boat shall—\n(A) hold—\n(i) a rope;",
                ""),
            provision(
                "harbour:4(a)",
                SUBSECTION,
                "Ropes.—\n(1) In general.—A boat shall—\n(A) hold—\n(i) a rope;",
                "Ropes.—"),
            provision(
                "harbour:4(a)(1)",
                PARAGRAPH,
                "In general.—A boat shall—\n(A) hold—\n(i) a rope;",
                "In general.—A boat shall—"),
            provision("harbour:4(a)(1)(A)", SUBPARAGRAPH, "hold—\n(i) a rope;", "hold—"),
            provision("harbour:4(a)(1)(A)(i)", CLAUSE, "a rope;", "a rope;"));
  }

  @Test
  void shouldKeepLabelsThatDifferOnlyInCaseApart() {
    // given
    var lower = level("subsection", "4/a", content("lower"));
    var upper = level("subsection", "4/A", content("upper"));

    // when
    var act = reader.read(details(), law(section("4", lower + upper)));

    // then
    assertThat(act.provisions())
        .extracting(provision -> provision.address().toString())
        .containsExactly("harbour:4", "harbour:4(a)", "harbour:4(A)");
  }

  @Test
  void shouldLeaveOutMarginNotesPageMarksAndSoftHyphens() {
    // given
    var text =
        "Boats that<page identifier=\"/us/stat/1/2\">1 STAT. 2</page>\nmoor at a har\u00adbour"
            + "<sidenote><p>Deadline.</p></sidenote> pay.";

    // when
    var act = reader.read(details(), law(section("4", content(text))));

    // then
    assertThat(act.provisions())
        .extracting(Provision::text)
        .containsExactly("Boats that moor at a harbour pay.");
  }

  @Test
  void shouldKeepAQuotedAmendmentAsTextOfTheProvisionThatMakesIt() {
    // given
    var amendment =
        "The Canal Act is amended by adding the following:<quotedContent><paragraph>"
            + "<num value=\"9\">“(9) </num><sidenote><p>Locks.</p></sidenote><chapeau>a lock—</chapeau>"
            + "<subparagraph><num value=\"A\">“(A) </num><content>of wood.”</content></subparagraph>"
            + "</paragraph></quotedContent>; and";

    // when
    var act = reader.read(details(), law(section("4", content(amendment))));

    // then
    assertThat(act.provisions())
        .containsExactly(
            provision(
                "harbour:4",
                SECTION,
                """
                The Canal Act is amended by adding the following:
                “(9) a lock—
                “(A) of wood.”; and\
                """,
                """
                The Canal Act is amended by adding the following:
                “(9) a lock—
                “(A) of wood.”; and\
                """));
  }

  @Test
  void shouldTakeTheTermsMarkedInDefinitions() {
    // given
    var definition =
        "<paragraph role=\"definitions\" identifier=\"/us/pl/1/2/s2/1\"><num value=\"1\">(1) </num>"
            + "<content>The terms “<term>quay</term>” and “<term>pier</term>” mean a wall.</content>"
            + "</paragraph>";
    var amendment =
        "<paragraph role=\"instruction\" identifier=\"/us/pl/1/2/s2/2\"><num value=\"2\">(2) </num>"
            + "<content>by adding “<quotedText>The term ‘<term>lock</term>’ means a gate."
            + "</quotedText>”.</content></paragraph>";

    // when
    var act = reader.read(details(), law(section("2", definition + amendment)));

    // then
    assertThat(act.structure().terms())
        .containsExactly(term("quay", "harbour:2(1)"), term("pier", "harbour:2(1)"));
  }

  @Test
  void shouldTakeOnlyTheTermsThatAMarkedProvisionDefines() {
    // given
    var borrowed =
        "<paragraph role=\"definitions\" identifier=\"/us/pl/1/2/s2/1\"><num value=\"1\">(1) </num>"
            + "<content>In this Act, the term “<term>quay</term>” has the meaning given the term"
            + " “<term>wharf</term>” in the Canal Act.</content></paragraph>";
    var reported =
        "<paragraph role=\"definitions\" identifier=\"/us/pl/1/2/s2/2\"><num value=\"2\">(2) </num>"
            + "<content>advice on the scope of the term “<term>pier</term>” and its use.</content>"
            + "</paragraph>";

    // when
    var act = reader.read(details(), law(section("2", borrowed + reported)));

    // then
    assertThat(act.structure().terms()).containsExactly(term("quay", "harbour:2(1)"));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("unreadable")
  void shouldRefuseAFileItCannotReadWhole(String reason, String file, String place) {
    // when
    var thrown = catchThrowable(() -> reader.read(details(), file));

    // then
    assertThat(thrown).isInstanceOf(ActMalformedException.class).hasMessageContaining(place);
  }
}
