package com.agentlab.regulation.domain.search;

import static com.agentlab.regulation.domain.corpus.ProvisionKind.ARTICLE;
import static com.agentlab.regulation.domain.corpus.ProvisionKind.PARAGRAPH;
import static com.agentlab.regulation.domain.corpus.ProvisionKind.POINT;
import static com.agentlab.regulation.domain.corpus.ProvisionKind.SECTION;
import static com.agentlab.regulation.domain.corpus.ProvisionKind.SUBSECTION;
import static com.agentlab.regulation.test.fixtures.ActFixtures.actOf;
import static com.agentlab.regulation.test.fixtures.ActFixtures.written;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import java.util.List;

import org.junit.jupiter.api.Test;

class SearchTextsTest {

  private static final ProvisionAddress ARTICLE_1 = ProvisionAddress.ofArticle("shop", "1");
  private static final ProvisionAddress PARAGRAPH_1 = ARTICLE_1.child("1");
  private static final ProvisionAddress POINT_A = PARAGRAPH_1.child("a");

  @Test
  void shouldSearchEachParagraphWholeUnderItsArticlesTitle() {
    // given
    var act =
        actOf(
            "shop",
            written(ARTICLE_1, ARTICLE, "1. Sell:\n(a) lamps.\n2. Rest.", ""),
            written(PARAGRAPH_1, PARAGRAPH, "Sell:\n(a) lamps.", "Sell:"),
            written(POINT_A, POINT, "lamps.", "lamps."),
            written(ARTICLE_1.child("2"), PARAGRAPH, "Rest.", "Rest."));

    // when
    var texts = SearchTexts.of(act, text -> true);

    // then
    assertThat(texts)
        .containsExactly(
            SearchText.whole(PARAGRAPH_1, "Scope\nSell:\n(a) lamps."),
            SearchText.whole(ARTICLE_1.child("2"), "Scope\nRest."));
  }

  @Test
  void shouldSearchEachSubsectionWholeUnderItsSectionsHeading() {
    // given
    var act =
        actOf(
            "shop",
            written(ARTICLE_1, SECTION, "(a) Sell:\n(1) lamps.\n(b) Rest.", ""),
            written(ARTICLE_1.child("a"), SUBSECTION, "Sell:\n(1) lamps.", "Sell:"),
            written(ARTICLE_1.child("a").child("1"), PARAGRAPH, "lamps.", "lamps."),
            written(ARTICLE_1.child("b"), SUBSECTION, "Rest.", "Rest."));

    // when
    var texts = SearchTexts.of(act, text -> true);

    // then
    assertThat(texts)
        .containsExactly(
            SearchText.whole(ARTICLE_1.child("a"), "Scope\nSell:\n(1) lamps."),
            SearchText.whole(ARTICLE_1.child("b"), "Scope\nRest."));
  }

  @Test
  void shouldSearchAnArticleWithoutParagraphsWhole() {
    // given
    var act =
        actOf(
            "shop",
            written(ARTICLE_1, ARTICLE, "Sell:\n(a) lamps.", "Sell:"),
            written(ARTICLE_1.child("a"), POINT, "lamps.", "lamps."));

    // when
    var texts = SearchTexts.of(act, text -> true);

    // then
    assertThat(texts).containsExactly(SearchText.whole(ARTICLE_1, "Scope\nSell:\n(a) lamps."));
  }

  @Test
  void shouldSearchALongParagraphByItsPointsAndItsOwnWords() {
    // given
    var act =
        actOf(
            "shop",
            written(ARTICLE_1, ARTICLE, "1. Sell:\n(a) lamps.\nNot on Sunday.", ""),
            written(
                PARAGRAPH_1,
                PARAGRAPH,
                "Sell:\n(a) lamps.\nNot on Sunday.",
                "Sell:\nNot on Sunday."),
            written(POINT_A, POINT, "lamps.", "lamps."));

    // when
    var texts = SearchTexts.of(act, text -> !text.contains("(a)"));

    // then
    assertThat(texts)
        .containsExactly(
            SearchText.whole(PARAGRAPH_1, "Scope\nSell:\nNot on Sunday."),
            SearchText.whole(POINT_A, "Scope\nlamps."));
  }

  @Test
  void shouldSearchWhatAnArticleSaysBeforeItsFirstParagraph() {
    // given
    var act =
        actOf(
            "shop",
            written(ARTICLE_1, ARTICLE, "In winter:\n1. Sell.", "In winter:"),
            written(PARAGRAPH_1, PARAGRAPH, "Sell.", "Sell."));

    // when
    var texts = SearchTexts.of(act, text -> true);

    // then
    assertThat(texts)
        .containsExactly(
            SearchText.whole(ARTICLE_1, "Scope\nIn winter:"),
            SearchText.whole(PARAGRAPH_1, "Scope\nSell."));
  }

  @Test
  void shouldComparePiecesOfOwnWordsThatAreTooLong() {
    // given
    var words = "Read:\n| oil | fat |\n| lamp oil or wick | any fat of a kind |";
    var act =
        actOf(
            "shop",
            written(ARTICLE_1, ARTICLE, "1. " + words, ""),
            written(PARAGRAPH_1, PARAGRAPH, words, words));

    // when
    var texts = SearchTexts.of(act, text -> text.length() <= 30);

    // then
    assertThat(texts)
        .containsExactly(
            new SearchText(
                PARAGRAPH_1,
                "Scope\n" + words,
                List.of(
                    "Scope\nRead:\n| oil | fat |",
                    "Scope\n| lamp oil or wick |",
                    "Scope\nany fat of a kind |")));
  }

  @Test
  void shouldRefuseATextThatFitsInNoWay() {
    // given
    var act =
        actOf(
            "shop",
            written(ARTICLE_1, ARTICLE, "1. Long.", ""),
            written(PARAGRAPH_1, PARAGRAPH, "Long.", "Long."));

    // when
    var thrown = catchThrowable(() -> SearchTexts.of(act, text -> false));

    // then
    assertThat(thrown)
        .isInstanceOf(ActMalformedException.class)
        .hasMessage("The embedding model cannot read the own words of shop:1(1) whole");
  }
}
