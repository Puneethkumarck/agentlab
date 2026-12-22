package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.EuActFixtures.article;
import static com.agentlab.regulation.test.fixtures.EuActFixtures.point;
import static com.agentlab.regulation.test.fixtures.EuActFixtures.provision;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EuActParserTest {

  private final EuActParser parser = new EuActParser();

  @Test
  void shouldGiveAParagraphItsPointsAndTheUnnumberedTextAfterIt() {
    // given
    var act =
        article(
            "7",
            """
            <div class="norm"><span class="no-parag">1.  </span>
              <div class="norm inline-element">Keepers shall keep a stock.</div></div>
            <p class="norm">The stock shall be:</p>
            %s%s
            <div class="norm"><span class="no-parag">2.  </span>
              <div class="norm inline-element">Second.</div></div>
            """
                .formatted(
                    point("(a) ", "<p class=\"norm\">dry; and</p>"),
                    point("(b) ", "<p class=\"norm\">safe.</p>")));

    // when
    var provisions = parser.parse("shop", act);

    // then
    assertThat(provisions)
        .containsExactly(
            provision(
                "shop:7",
                ProvisionKind.ARTICLE,
                """
                1. Keepers shall keep a stock.
                The stock shall be:
                (a) dry; and
                (b) safe.
                2. Second.\
                """,
                ""),
            provision(
                "shop:7(1)",
                ProvisionKind.PARAGRAPH,
                """
                Keepers shall keep a stock.
                The stock shall be:
                (a) dry; and
                (b) safe.\
                """,
                """
                Keepers shall keep a stock.
                The stock shall be:\
                """),
            provision("shop:7(1)(a)", ProvisionKind.POINT, "dry; and", "dry; and"),
            provision("shop:7(1)(b)", ProvisionKind.POINT, "safe.", "safe."),
            provision("shop:7(2)", ProvisionKind.PARAGRAPH, "Second.", "Second."));
  }

  @Test
  void shouldKeepAParagraphsOwnWordsBeforeAndAfterItsPoints() {
    // given
    var act =
        article(
            "7",
            "<p class=\"norm\">The stock shall be:</p>"
                + point("(a) ", "<p class=\"norm\">dry.</p>")
                + "<p class=\"norm\">Point (a) does not apply to lamps.</p>");

    // when
    var provisions = parser.parse("shop", act);

    // then
    assertThat(provisions.getFirst())
        .returns("The stock shall be:", Provision::opening)
        .returns("The stock shall be:\nPoint (a) does not apply to lamps.", Provision::ownText);
  }

  @Test
  void shouldPutThePointsOfAnArticleWithoutParagraphsBelowTheArticle() {
    // given
    var act =
        article(
            "2",
            "<p class=\"norm\">In this act:</p>"
                + point("1. ", "<p class=\"norm\">‘shop’ means a place;</p>")
                + point("2. ", "<p class=\"norm\">‘keeper’ means a person.</p>"));

    // when
    var provisions = parser.parse("shop", act);

    // then
    assertThat(provisions)
        .extracting(provision -> provision.address().toString())
        .containsExactly("shop:2", "shop:2(1)", "shop:2(2)");
  }

  @Test
  void shouldKeepDashItemsInTheTextOfTheirPoint() {
    // given
    var act =
        article(
            "3",
            point(
                "(a) ",
                "<p class=\"norm\">none of these:</p>"
                    + point("— ", "<p class=\"norm\">a kiosk;</p>")
                    + point("— ", "<p class=\"norm\">a stall.</p>")));

    // when
    var provisions = parser.parse("shop", act);

    // then
    assertThat(provisions)
        .element(1)
        .returns("shop:3(a)", provision -> provision.address().toString())
        .returns("none of these:\n— a kiosk;\n— a stall.", Provision::text);
    assertThat(provisions).hasSize(2);
  }

  @Test
  void shouldKeepAQuotedAmendmentInTheTextThatQuotesIt() {
    // given
    var act =
        article(
            "4",
            point(
                    "(a) ",
                    "<p class=\"norm\">point 15 is replaced:</p>"
                        + point("‘15. ", "<p class=\"norm\">Selling.</p>")
                        + point("16. ", "<p class=\"norm\">Buying.’;</p>"))
                + point("(b) ", "<p class=\"norm\">point 17 is deleted.</p>"));

    // when
    var provisions = parser.parse("shop", act);

    // then
    assertThat(provisions)
        .extracting(provision -> provision.address().toString())
        .containsExactly("shop:4", "shop:4(a)", "shop:4(b)");
    assertThat(provisions.get(1).text())
        .isEqualTo("point 15 is replaced:\n‘15. Selling.\n16. Buying.’;");
  }

  @Test
  void shouldKeepAQuoteOpenPastAQuotedTermAtTheEndOfALine() {
    // given
    var act =
        article(
            "4",
            "<p class=\"norm\">The following is inserted:</p>"
                + point("‘15. ", "<p class=\"norm\">Issuing what is called ‘e-money’;</p>")
                + point("16. ", "<p class=\"norm\">Issuing tokens.’.</p>"));

    // when
    var provisions = parser.parse("shop", act);

    // then
    assertThat(provisions)
        .singleElement()
        .returns(
            "The following is inserted:\n‘15. Issuing what is called ‘e-money’;\n16. Issuing tokens.’.",
            Provision::text);
  }

  @Test
  void shouldKeepAQuoteThatOpensInAPlainParagraph() {
    // given
    var act =
        article(
            "4",
            "<p class=\"norm\">‘3. Member States shall:</p>"
                + point("(a) ", "<p class=\"norm\">sell; and</p>")
                + point("(b) ", "<p class=\"norm\">buy.’.</p>"));

    // when
    var provisions = parser.parse("shop", act);

    // then
    assertThat(provisions)
        .singleElement()
        .returns("‘3. Member States shall:\n(a) sell; and\n(b) buy.’.", Provision::text);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "<div class=\"norm\">Shops shall: <p class=\"norm\">sell.</p></div>",
        "<div><div class=\"norm\"><span class=\"no-parag\">1. </span><p>Text.</p></div></div>",
        "<div class=\"grid-container\"><div><span>(a) </span></div></div>",
        "<div class=\"grid-container\"><div><span>(a) </span></div><div></div></div>"
      })
  void shouldRefuseAnArticleItCannotReadWhole(String body) {
    // given
    var act = article("7", body);

    // when
    var thrown = catchThrowable(() -> parser.parse("shop", act));

    // then
    assertThat(thrown).isInstanceOf(ActMalformedException.class).hasMessageContaining("shop:7");
  }

  @Test
  void shouldLeaveOutFootnoteMarksAndVersionMarkers() {
    // given
    var act =
        article(
            "5",
            """
            <p class="modref"><a class="arrow">▼M1</a></p>
            <p class="norm"><span class="boldface">►C1</span> Directive 2009/138/EC (<a href="#E0001" id="src.E0001"> <span class="superscript">1</span> </a>) applies
              here (<a href="#E0002"><span>*13</span></a>). <span class="boldface"> ◄ </span></p>
            """);

    // when
    var provisions = parser.parse("shop", act);

    // then
    assertThat(provisions)
        .singleElement()
        .returns("Directive 2009/138/EC applies here.", Provision::text);
  }

  @Test
  void shouldRefuseTwoProvisionsWithOneAddress() {
    // given
    var paragraph =
        "<div class=\"norm\"><span class=\"no-parag\">1.  </span><div class=\"norm\">Text.</div></div>";
    var act = article("7", paragraph + paragraph);

    // when
    var thrown = catchThrowable(() -> parser.parse("shop", act));

    // then
    assertThat(thrown).isInstanceOf(ActMalformedException.class).hasMessageContaining("shop:7(1)");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "<div class=\"eli-subdivision\" id=\"art_9\"><p class=\"title-article-norm\">Article 9</p></div>",
        "<div class=\"eli-subdivision\" id=\"art_9\"><p class=\"stitle-article-norm\">Title</p></div>",
        "<div class=\"eli-subdivision\" id=\"art_9\"><p class=\"title-article-norm\">Annex</p>"
            + "<p class=\"stitle-article-norm\">Title</p></div>"
      })
  void shouldRefuseAnArticleWithoutANumberOrATitle(String act) {
    // when
    var thrown = catchThrowable(() -> parser.parse("shop", act));

    // then
    assertThat(thrown)
        .isInstanceOf(ActMalformedException.class)
        .hasMessageContaining("shop")
        .hasMessageContaining("art_9");
  }

  @Test
  void shouldRefuseAFileWithoutArticles() {
    // when
    var thrown = catchThrowable(() -> parser.parse("shop", "<html><p>Not found</p></html>"));

    // then
    assertThat(thrown).isInstanceOf(ActMalformedException.class).hasMessageContaining("shop");
  }
}
