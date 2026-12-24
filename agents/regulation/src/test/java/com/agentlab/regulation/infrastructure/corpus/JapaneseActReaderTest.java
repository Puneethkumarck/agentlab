package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.domain.corpus.ProvisionKind.ARTICLE;
import static com.agentlab.regulation.domain.corpus.ProvisionKind.PARAGRAPH;
import static com.agentlab.regulation.domain.corpus.ProvisionKind.POINT;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.act;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.article;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.caption;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.details;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.item;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.paragraph;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.row;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.run;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.styled;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.subItem;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.table;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.wordFile;
import static com.agentlab.regulation.test.fixtures.JapaneseActFixtures.zipped;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class JapaneseActReaderTest {

  private final JapaneseActReader reader = new JapaneseActReader();

  static Stream<Arguments> unreadable() {
    var one = article("1  Light it.");
    return Stream.of(
        Arguments.of("no Word file", "<html/>".getBytes(UTF_8), "beacon: it is no Word file"),
        Arguments.of("another ZIP file", zipped("a.txt", "x"), "beacon: it is no Word file"),
        Arguments.of("an empty body", wordFile(""), "The act beacon has no article"),
        Arguments.of("no article", act(), "The act beacon has no article"),
        Arguments.of("no chapter", wordFile(one), "beacon: it has no chapter"),
        Arguments.of(
            "an article before the first chapter",
            wordFile(one + styled("en3", "Chapter I General Provisions") + one),
            "beacon: an article stands before the first chapter"),
        Arguments.of(
            "an article without a number",
            act(article("  Light it.")),
            "beacon: \"Article   Light it.\" does not follow"),
        Arguments.of(
            "an article with an endless number",
            act(article("99999999999  Light it.")),
            "beacon: \"Article 99999999999  Light it.\" does not follow"),
        Arguments.of(
            "an article that is left out",
            act(one, article("3  Dim it.")),
            "beacon:1(1): \"Article 3  Dim it.\" does not follow"),
        Arguments.of(
            "a paragraph that is left out",
            act(article("1  (1) Light it."), paragraph("(3) Dim it.")),
            "beacon:1(1): \"(3) Dim it.\" does not follow"),
        Arguments.of(
            "a paragraph after one without a number",
            act(one, paragraph("(2) Dim it.")),
            "beacon:1(1): \"(2) Dim it.\" does not follow"),
        Arguments.of(
            "an article that starts with paragraph 2",
            act(article("1  (2) Light it.")),
            "beacon:1: \"(2) Light it.\" does not follow"),
        Arguments.of(
            "an item with the number of a paragraph",
            act(one, item("(2) Dim it.")),
            "beacon:1(1): \"(2) Dim it.\" does not follow"),
        Arguments.of(
            "a sub-item outside an item",
            act(one, subItem("(a) dim")),
            "beacon:1(1): \"(a) dim\" does not follow"),
        Arguments.of(
            "a paragraph outside an article",
            act(paragraph("(1) Dim it.")),
            "beacon: \"(1) Dim it.\" does not follow"),
        Arguments.of(
            "an item outside an article",
            act(item("(i) dim")),
            "beacon: \"(i) dim\" does not follow"),
        Arguments.of(
            "a table outside an article",
            act(table(row("a", "b"))),
            "beacon: a table stands outside an article"),
        Arguments.of(
            "a caption at the end", act(one, caption("Fog")), "the caption (Fog) has no article"),
        Arguments.of(
            "two captions",
            act(caption("Lights"), caption("Fog"), one),
            "the caption (Lights) has no article"),
        Arguments.of(
            "a caption before an item",
            act(one, caption("Fog"), item("(i) dim"), article("2  Dim it.")),
            "the caption (Fog) has no article"),
        Arguments.of(
            "a caption before a table",
            act(one, caption("Fog"), table(row("a", "b")), article("2  Dim it.")),
            "the caption (Fog) has no article"),
        Arguments.of(
            "a caption at the end of a chapter",
            act(one, caption("Fog"), styled("en3", "Chapter II Fog"), article("2  Dim it.")),
            "the caption (Fog) has no article"),
        Arguments.of(
            "a chapter that is left out",
            act(one, styled("en3", "Chapter III Fog"), article("2  Dim it.")),
            "\"Chapter III Fog\" does not follow"),
        Arguments.of(
            "a section that is left out",
            act(styled("enf2", "Section 2 Fog"), one),
            "\"Section 2 Fog\" does not follow"),
        Arguments.of(
            "a chapter without a heading",
            act(one, styled("en3", "Chapter II")),
            "\"Chapter II\" does not follow"),
        Arguments.of(
            "a style that is not known",
            act(one, styled("enf7", "Lost words")),
            "beacon:1(1): \"Lost words\" has the unknown style enf7"),
        Arguments.of(
            "text without a style",
            act(one, "<w:p>" + run("Lost") + "</w:p>"),
            "beacon:1(1): \"Lost\" has the unknown style none"),
        Arguments.of(
            "a cell with another style",
            act(one, table("<w:tr><w:tc>" + item("(i) x") + "</w:tc></w:tr>")),
            "beacon: a table cell in block 6 has an unknown style"),
        Arguments.of(
            "an element that is not known",
            act(one, "<w:p><w:r><w:footnoteReference/></w:r></w:p>"),
            "beacon: block 6 holds the unknown element w:footnoteReference"),
        Arguments.of(
            "a block that is not known",
            act(one, "<w:sdt>" + item("(i) x") + "</w:sdt>"),
            "beacon: block 6 holds the unknown element w:sdt"));
  }

  @Test
  void shouldMakeEveryLevelAProvisionUnderTheArticlesCaption() {
    // given
    var file =
        act(
            caption("Lights"),
            article("1  (1) A keeper lights:"),
            item("(i) the lamp:"),
            subItem("(a) of oil; or"),
            subItem("(b) of gas; and"),
            item("(ii) the bell."),
            paragraph("(2) In fog, the horn."));

    // when
    var act = reader.read(details(), file);

    // then
    assertThat(act.provisions())
        .extracting(
            provision -> provision.address().toString(), Provision::kind, Provision::ownText)
        .containsExactly(
            tuple("beacon:1", ARTICLE, ""),
            tuple("beacon:1(1)", PARAGRAPH, "A keeper lights:"),
            tuple("beacon:1(1)(i)", POINT, "the lamp:"),
            tuple("beacon:1(1)(i)(a)", POINT, "of oil; or"),
            tuple("beacon:1(1)(i)(b)", POINT, "of gas; and"),
            tuple("beacon:1(1)(ii)", POINT, "the bell."),
            tuple("beacon:1(2)", PARAGRAPH, "In fog, the horn."));
    assertThat(act.provisions()).extracting(Provision::articleTitle).containsOnly("Lights");
    assertThat(act.provisions().getFirst().text())
        .isEqualTo(
            """
            (1) A keeper lights:
            (i) the lamp:
            (a) of oil; or
            (b) of gas; and
            (ii) the bell.
            (2) In fog, the horn.\
            """);
  }

  @Test
  void shouldMakeAnUnnumberedParagraphTheFirstWithoutShowingANumber() {
    // when
    var act = reader.read(details(), act(article("1  A keeper lights:"), item("(i) the lamp.")));

    // then
    assertThat(act.provisions())
        .extracting(provision -> provision.address().toString(), Provision::text)
        .containsExactly(
            tuple("beacon:1", "A keeper lights:\n(i) the lamp."),
            tuple("beacon:1(1)", "A keeper lights:\n(i) the lamp."),
            tuple("beacon:1(1)(i)", "the lamp."));
  }

  @Test
  void shouldReadArticlesInsertedBetweenOthers() {
    // given
    var numbers = List.of("1", "2", "2-2", "2-3", "3", "3-2", "3-2-2", "3-3", "4");
    var articles = numbers.stream().map(number -> article(number + "  Light it."));

    // when
    var act = reader.read(details(), act(articles.toArray(String[]::new)));

    // then
    assertThat(act.provisions())
        .filteredOn(provision -> provision.kind() == ARTICLE)
        .extracting(provision -> provision.address().article())
        .containsExactlyElementsOf(numbers);
  }

  @Test
  void shouldNameArticlesWithoutACaptionAfterTheirSectionOrChapter() {
    // given
    var file =
        act(
            article("1  Light it."),
            styled("en3", "Chapter I-2 Fog"),
            article("2  Dim it."),
            styled("enf2", "Section 1 Horns"),
            article("3  Blow it."),
            styled("en3", "Chapter II Penal Provisions"),
            article("4  Pay."));

    // when
    var act = reader.read(details(), file);

    // then
    assertThat(act.provisions())
        .filteredOn(provision -> provision.kind() == ARTICLE)
        .extracting(Provision::articleTitle)
        .containsExactly("General Provisions", "Fog", "Horns", "Penal Provisions");
    assertThat(act.structure().divisions())
        .containsExactly(
            new Division("beacon", "Chapter I", "General Provisions", List.of("1")),
            new Division("beacon", "Chapter I-2", "Fog", List.of("2", "3")),
            new Division("beacon", "Chapter I-2, Section 1", "Horns", List.of("3")),
            new Division("beacon", "Chapter II", "Penal Provisions", List.of("4")));
  }

  @Test
  void shouldKeepATableWholeInTheProvisionItStandsIn() {
    // given
    var file =
        act(
            article("1  (1) Light it."),
            paragraph("(2) Read these words as follows:"),
            table(
                row("Article 1", "lamp", "horn", ""),
                row("", "light", "blow", ""),
                row("Article 2", "", "fog", ""),
                row("", "", "", "")),
            paragraph("(3) Dim it."));

    // when
    var act = reader.read(details(), file);

    // then
    assertThat(act.provisions())
        .filteredOn(provision -> provision.address().toString().equals("beacon:1(2)"))
        .singleElement()
        .returns(
            """
            Read these words as follows:
            | Article 1 | lamp | horn |
            | | light | blow |
            | Article 2 | | fog |\
            """,
            Provision::text);
  }

  @Test
  void shouldRepeatACellThatSpansRowsInEachOfThem() {
    // given
    var spanning = "<w:tc><w:tcPr><w:vMerge w:val=\"restart\"/></w:tcPr>%s</w:tc>";
    var goingOn = "<w:tc><w:tcPr><w:vMerge/></w:tcPr>%s</w:tc>".formatted(styled("jaen", ""));
    var plain = "<w:tc>%s</w:tc>";
    var file =
        act(
            article("1  Read these words as follows:"),
            table(
                "<w:tr>"
                    + spanning.formatted(styled("jaen", "Article 2"))
                    + plain.formatted(styled("jaen", "lamp"))
                    + "</w:tr>",
                "<w:tr>" + goingOn + plain.formatted(styled("jaen", "horn")) + "</w:tr>",
                "<w:tr>" + goingOn + plain.formatted(styled("jaen", "bell")) + "</w:tr>"));

    // when
    var act = reader.read(details(), file);

    // then
    assertThat(act.provisions().getFirst().text().lines().skip(1))
        .containsExactly("| Article 2 | lamp |", "| Article 2 | horn |", "| Article 2 | bell |");
  }

  @Test
  void shouldNumberItemsPastFortyAsTheLawDoes() {
    // given
    var numbers =
        ("i ii iii iv v vi vii viii ix x xi xii xiii xiv xv xvi xvii xviii xix xx xxi xxii xxiii"
                + " xxiv xxv xxvi xxvii xxviii xxix xxx xxxi xxxii xxxiii xxxiv xxxv xxxvi xxxvii"
                + " xxxviii xxxix xl xli")
            .split(" ");
    var items = Stream.of(numbers).map(number -> item("(" + number + ") dim it;"));
    var body = Stream.concat(Stream.of(article("1  A keeper shall:")), items);

    // when
    var act = reader.read(details(), act(body.toArray(String[]::new)));

    // then
    assertThat(act.provisions().getLast().address()).hasToString("beacon:1(1)(xli)");
  }

  @Test
  void shouldKeepWordsApartAtBreaksAndTogetherAcrossRuns() {
    // given
    var split = "<w:p><w:pPr><w:pStyle w:val=\"enf3\"/></w:pPr>%s%s</w:p>";
    var cell = "<w:p><w:pPr><w:pStyle w:val=\"jaen\"/></w:pPr>%s<w:r><w:br/></w:r>%s</w:p>";
    var file =
        act(
            split.formatted(run("Article 1  Light the la"), run("mp now.")),
            table("<w:tr><w:tc>" + cell.formatted(run("oil"), run("lamp")) + "</w:tc></w:tr>"));

    // when
    var act = reader.read(details(), file);

    // then
    assertThat(act.provisions().getFirst().text()).isEqualTo("Light the lamp now.\n| oil lamp |");
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("unreadable")
  void shouldRefuseAFileItCannotReadWhole(String reason, byte[] file, String place) {
    // when
    var thrown = catchThrowable(() -> reader.read(details(), file));

    // then
    assertThat(thrown).isInstanceOf(ActMalformedException.class).hasMessageContaining(place);
  }
}
