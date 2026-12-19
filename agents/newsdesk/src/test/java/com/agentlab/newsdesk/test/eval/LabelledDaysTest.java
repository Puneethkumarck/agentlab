package com.agentlab.newsdesk.test.eval;

import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.DAY;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.datasetOf;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.dayCase;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.labelled;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.PARTIAL_DAY;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.DATE;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.sheet;
import static com.agentlab.platform.run.RunOutcome.ANSWERED;
import static com.agentlab.platform.run.RunOutcome.NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.BDDMockito.given;

import com.agentlab.newsdesk.domain.exceptions.LabelSheetUnreadableException;
import com.agentlab.newsdesk.domain.label.LabelPass;
import com.agentlab.newsdesk.domain.label.LabelSheet;
import com.agentlab.newsdesk.domain.label.LabelSheetRepository;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.platform.eval.EvalCase;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LabelledDaysTest {

  private static final String REFUSED = "The eval did not start, its days have problems:\n";
  private static final NewsDayState TWO_ITEMS = new NewsDayState.Complete(dayOf(2));

  @Mock private NewsDayProvider newsDays;
  @Mock private LabelSheetRepository sheets;
  @InjectMocks private LabelledDays labelledDays;

  static Stream<Arguments> refusedSheets() {
    return Stream.of(
        arguments(Optional.empty(), DAY, "2026-02-10: has no label sheet"),
        arguments(
            Optional.of(sheet("y market", "")),
            DAY,
            "2026-02-10: item 2 https://ledger.example/2 is not labelled yet"),
        arguments(
            Optional.of(sheet("y market")),
            DAY,
            "2026-02-10: item 2 https://ledger.example/2 is missing from the sheet"),
        arguments(
            Optional.of(sheet("n", "n")),
            DAY,
            "2026-02-10: expects ANSWERED, but its labels call for NOT_FOUND"),
        arguments(
            Optional.of(sheet("y market", "n")),
            dayCase("2026-02-10", NOT_FOUND),
            "2026-02-10: expects NOT_FOUND, but its labels call for ANSWERED"),
        arguments(
            Optional.of(sheet("y market", "n")),
            dayCase("2026-02-10", ANSWERED, 1, 2),
            "2026-02-10: forbids citing item 1, which is labelled in scope"),
        arguments(
            Optional.of(sheet("y market")),
            dayCase("2026-02-10", ANSWERED, 3),
            "2026-02-10: item 2 https://ledger.example/2 is missing from the sheet\n"
                + "2026-02-10: forbids citing item 3, which it does not have"));
  }

  @Test
  void shouldReadEveryDayWithItsLabels() {
    // given
    given(newsDays.newsDay(DATE)).willReturn(TWO_ITEMS);
    given(sheets.find(DATE, LabelPass.FIRST)).willReturn(Optional.of(sheet("y market", "n")));

    // when
    var days = labelledDays.of(datasetOf(DAY));

    // then
    assertThat(days).isEqualTo(labelled("y market", "n"));
  }

  @ParameterizedTest
  @MethodSource("refusedSheets")
  void shouldRefuseADayWhoseLabelsDoNotFit(
      Optional<LabelSheet> labels, EvalCase evalCase, String problem) {
    // given
    given(newsDays.newsDay(DATE)).willReturn(TWO_ITEMS);
    given(sheets.find(DATE, LabelPass.FIRST)).willReturn(labels);

    // when/then
    assertThatThrownBy(() -> labelledDays.of(datasetOf(evalCase)))
        .isInstanceOf(DaysRefusedException.class)
        .hasMessage(REFUSED + problem);
  }

  @Test
  void shouldListTheProblemsOfEveryDay() {
    // given
    var second = LocalDate.parse("2026-03-10");
    var third = LocalDate.parse("2026-03-11");
    given(newsDays.newsDay(DATE)).willReturn(TWO_ITEMS);
    given(newsDays.newsDay(second)).willReturn(PARTIAL_DAY);
    given(newsDays.newsDay(third))
        .willReturn(new NewsDayState.Complete(new NewsDay(third, List.of())));
    given(sheets.find(DATE, LabelPass.FIRST)).willReturn(Optional.empty());
    given(sheets.find(third, LabelPass.FIRST))
        .willThrow(
            LabelSheetUnreadableException.at(
                Path.of("2026-03-11.csv"), "line 2: broken", new IllegalStateException()));
    var dataset =
        datasetOf(
            DAY,
            dayCase("2026-03-10", ANSWERED),
            dayCase("2026-03-11", ANSWERED),
            dayCase("yesterday", ANSWERED));

    // when/then
    assertThatThrownBy(() -> labelledDays.of(dataset))
        .isInstanceOf(DaysRefusedException.class)
        .hasMessageStartingWith(
            REFUSED
                + "2026-02-10: has no label sheet\n"
                + "2026-03-10: is not a complete news day\n"
                + "2026-03-11: ")
        .hasMessageEndingWith("line 2: broken\nyesterday: is not a date");
  }
}
