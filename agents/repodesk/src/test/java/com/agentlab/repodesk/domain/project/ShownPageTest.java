package com.agentlab.repodesk.domain.project;

import static com.agentlab.repodesk.test.fixtures.ProjectPageFixtures.comments;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.answer.Source;

import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class ShownPageTest {

  @Test
  void shouldShowAPageThatFitsAsItIs() {
    // given
    var page = comments("short", "also short");
    var expected = new ShownPage(page.items(), null);

    // when
    var shown = ShownPage.of(page, 1_000, value -> value.toString().length());

    // then
    assertThat(shown).isEqualTo(expected);
  }

  @Test
  void shouldShortenOnlyTheLongBodiesSoThatEveryItemIsShown() {
    // given
    var page = comments("a".repeat(5_000), "short", "b".repeat(800), "c".repeat(5_000));

    // when
    var shown = ShownPage.of(page, 3_000, value -> value.toString().length());

    // then
    assertThat(shown.cut()).isNull();
    assertThat(shown.items()).hasSize(4);
    assertThat(shown.items().get(1)).isEqualTo(page.items().get(1));
    assertThat(shown.items().get(2)).isEqualTo(page.items().get(2));
    assertThat(shown.items().getFirst().facts().get("body_cut").toString())
        .matches("the first 8\\d\\d of 5000 characters");
    assertThat(shown.items().toString().length()).isLessThan(3_000);
  }

  @Test
  void shouldNameTheItemsThatDoNotFit() {
    // given
    var items =
        IntStream.rangeClosed(1, 4)
            .mapToObj(number ->
                new ProjectItem(
                    new Source("issue #" + number, "url" + number),
                    Map.of("title", "t".repeat(300))))
            .toList();

    // when
    var shown =
        ShownPage.of(new ProjectPage(items, 4, null), 1_000, value -> value.toString().length());

    // then
    assertThat(shown)
        .isEqualTo(
            new ShownPage(
                items.subList(0, 2),
                "Cut: 2 of the 4 items on this page are shown. Not shown: issue #3, issue #4."
                    + " Read them one by one, or narrow the list."));
  }
}
