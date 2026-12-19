package com.agentlab.newsdesk.domain.label;

import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.linkOf;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.row;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.sheet;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.sheetOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.domain.newsday.ItemLink;

import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class LabelSheetTest {

  static Stream<Arguments> sheetsWithOrWithoutLabels() {
    return Stream.of(
        arguments(sheet("", ""), false),
        arguments(sheet("", "n"), true),
        arguments(sheet(" market"), true),
        arguments(sheetOf(), false));
  }

  @ParameterizedTest
  @CsvSource(
      nullValues = "-",
      value = {
        "'',is not labelled yet",
        "' market',is not labelled yet",
        "maybe,'has the mark ''maybe'', not y or n'",
        "y,is marked y but has no category",
        "y sport,has the unknown category 'sport'",
        "n market,is marked n but has the category 'market'"
      })
  void shouldNameWhatIsWrongWithARow(String marks, String problem) {
    // given
    var sheet = sheet(marks);

    // when
    var problems = sheet.problems(dayOf(1));

    // then
    assertThat(problems).containsExactly("item 1 %s %s".formatted(linkOf(1), problem));
  }

  @Test
  void shouldListMissingExtraAndRepeatedItems() {
    // given
    var sheet = sheetOf(row(1, "n", ""), row(1, "n", ""), row(7, "n", ""));

    // when
    var problems = sheet.problems(dayOf(2));

    // then
    assertThat(problems)
        .containsExactly(
            "item 1 https://ledger.example/1 is listed twice",
            "https://ledger.example/7 is not an item of the day",
            "item 2 https://ledger.example/2 is missing from the sheet");
  }

  @Test
  void shouldListEveryKindOfProblemAtOnce() {
    // given
    var sheet = sheetOf(row(1, "", ""), row(2, "maybe", ""), row(3, "y", ""), row(7, "n", ""));

    // when
    var problems = sheet.problems(dayOf(4));

    // then
    assertThat(problems)
        .containsExactly(
            "item 1 https://ledger.example/1 is not labelled yet",
            "item 2 https://ledger.example/2 has the mark 'maybe', not y or n",
            "item 3 https://ledger.example/3 is marked y but has no category",
            "https://ledger.example/7 is not an item of the day",
            "item 4 https://ledger.example/4 is missing from the sheet");
  }

  @Test
  void shouldReadMarksInAnyLetterCaseAndLinksWithTrackingParameters() {
    // given
    var sheet =
        sheetOf(
            new LabelRow(linkOf(1) + "?utm_source=rss", " Y ", "Regulation"),
            row(2, "N", ""),
            row(3, "y", "none"));

    // when
    var problems = sheet.problems(dayOf(3));

    // then
    assertThat(problems).isEmpty();
    assertThat(sheet.labels())
        .isEqualTo(
            Map.of(
                new ItemLink(linkOf(1)), new Label(true, Category.REGULATION),
                new ItemLink(linkOf(2)), new Label(false, null),
                new ItemLink(linkOf(3)), new Label(true, null)));
  }

  @ParameterizedTest
  @MethodSource("sheetsWithOrWithoutLabels")
  void shouldHaveLabelsOnceAnyCellIsFilled(LabelSheet sheet, boolean expected) {
    // when
    var hasLabels = sheet.hasLabels();

    // then
    assertThat(hasLabels).isEqualTo(expected);
  }
}
